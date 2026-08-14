package com.rlogistics.cskh.service;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;

@Service
public class FeedbackAnalysisService {

    private final ChatModel chatModel;

    public FeedbackAnalysisService(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    public String analyzeFeedback(String feedbackText) {
        String promptText = """
                Bạn là trợ lý AI của hệ thống CSKH R-Logistics.
                Hãy phân tích phản hồi khách hàng sau đây và trả về:
                - Cảm xúc chính của khách hàng
                - Vấn đề hoặc nhu cầu nổi bật
                - Mức độ ưu tiên xử lý
                - Gợi ý hành động cho đội CSKH

                Phản hồi khách hàng:
                %s
                """.formatted(feedbackText);

        ChatResponse response = chatModel.call(new Prompt(promptText));

        if (response == null || response.getResult() == null
                || response.getResult().getOutput() == null) {
            return "";
        }

        return response.getResult().getOutput().getText();
    }
}
