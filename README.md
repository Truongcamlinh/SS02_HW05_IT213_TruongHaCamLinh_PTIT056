# Bài 5: Thiết kế Loosely Coupled với Spring AI

## 1. Lớp `FeedbackAnalysisService`

Service nghiệp vụ chỉ inject interface `ChatModel` của Spring AI, không inject trực tiếp `OllamaChatModel` hoặc `OpenAiChatModel`.

File mã nguồn:

```text
src/main/java/com/rlogistics/cskh/service/FeedbackAnalysisService.java
```

## 2. Vì sao inject `ChatModel` là Loosely Coupled?

`FeedbackAnalysisService` chỉ cần biết một khả năng trừu tượng: gọi mô hình chat AI và nhận kết quả phân tích. Nó không cần biết model đang chạy bằng Ollama local, OpenAI cloud hay OpenRouter.

Khi inject `ChatModel`, service phụ thuộc vào interface chung:

```java
private final ChatModel chatModel;
```

Thay vì phụ thuộc vào implementation cụ thể:

```java
private final OllamaChatModel chatModel;
private final OpenAiChatModel chatModel;
```

Cách thiết kế này thể hiện nguyên lý **Programming to Interface**:

- Code nghiệp vụ ổn định hơn vì không bị gắn cứng với một nhà cung cấp AI.
- Có thể đổi runtime AI bằng cấu hình Spring, không cần sửa `FeedbackAnalysisService`.
- Dễ test hơn vì có thể mock `ChatModel`.
- Dễ mở rộng hơn nếu sau này thêm provider khác.

Nói ngắn gọn: service xử lý nghiệp vụ chỉ quan tâm **hợp đồng sử dụng AI**, còn việc chọn AI local hay cloud là trách nhiệm của tầng cấu hình.

## 3. Tránh lỗi trùng bean khi có cả Ollama và OpenAI starter

Nếu dự án nạp cả hai starter Ollama và OpenAI, Spring có thể có nhiều bean cùng kiểu `ChatModel`. Khi đó constructor sau có thể gây lỗi ambiguous bean:

```java
public FeedbackAnalysisService(ChatModel chatModel) {
    this.chatModel = chatModel;
}
```

Có hai cách phổ biến để Spring biết cần inject bean nào.

## Cách 1: Dùng `@Profile`

Tạo bean theo từng profile. Khi chạy profile `local`, chỉ bean Ollama được tạo. Khi chạy profile `cloud`, chỉ bean OpenAI được tạo.

```java
package com.rlogistics.cskh.config;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
public class AiModelConfig {

    @Bean
    @Profile("local")
    public ChatModel localChatModel(OllamaChatModel ollamaChatModel) {
        return ollamaChatModel;
    }

    @Bean
    @Profile("cloud")
    public ChatModel cloudChatModel(OpenAiChatModel openAiChatModel) {
        return openAiChatModel;
    }
}
```

Chạy local:

```bash
./gradlew bootRun --args='--spring.profiles.active=local'
```

Chạy cloud:

```bash
export OPENROUTER_API_KEY="your_openrouter_api_key"
./gradlew bootRun --args='--spring.profiles.active=cloud'
```

## Cách 2: Dùng `@Primary`

Nếu muốn một model là mặc định khi có nhiều bean cùng kiểu, đánh dấu bean đó bằng `@Primary`.

```java
package com.rlogistics.cskh.config;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class AiModelConfig {

    @Bean
    @Primary
    public ChatModel primaryChatModel(OllamaChatModel ollamaChatModel) {
        return ollamaChatModel;
    }
}
```

Với `@Primary`, nếu `FeedbackAnalysisService` yêu cầu một `ChatModel`, Spring sẽ ưu tiên bean được đánh dấu `@Primary`.

Trong bài toán cần switch linh hoạt giữa local và cloud, `@Profile` thường phù hợp hơn vì lựa chọn model được điều khiển rõ ràng bằng cấu hình môi trường.
