package com.project.cyberassistant.rag.service;

import com.project.cyberassistant.common.exception.ExternalServiceException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Component
public class SpringAiRagLlmClient implements RagLlmClient {

    private static final Logger log = LoggerFactory.getLogger(SpringAiRagLlmClient.class);

    private final ObjectProvider<ChatClient.Builder> chatClientBuilderProvider;

    public SpringAiRagLlmClient(ObjectProvider<ChatClient.Builder> chatClientBuilderProvider) {
        this.chatClientBuilderProvider = chatClientBuilderProvider;
    }

    @Override
    public String generate(String systemPrompt, String userPrompt) {
        ChatClient.Builder builder = chatClientBuilderProvider.getIfAvailable();
        if (builder == null) {
            throw new ExternalServiceException("Spring AI ChatClient is not configured in this runtime profile", null);
        }
        try {
            ChatClient chatClient = builder.build();
            String content = chatClient.prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .call()
                    .content();
            if (content == null || content.isBlank()) {
                throw new ExternalServiceException("LLM returned an empty response", null);
            }
            return content.trim();
        } catch (ExternalServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("LLM generation call failed: {}", ex.getMessage(), ex);
            throw new ExternalServiceException("AI language model service is temporarily unavailable", ex);
        }
    }
}
