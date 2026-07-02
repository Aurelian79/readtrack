package com.readtrack.ai.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Slf4j
@Component
public class SpringAiGateway {

    private static final Duration GENERATE_TIMEOUT = Duration.ofSeconds(30);

    private final ObjectProvider<ChatClient.Builder> chatClientBuilderProvider;

    public SpringAiGateway(ObjectProvider<ChatClient.Builder> chatClientBuilderProvider) {
        this.chatClientBuilderProvider = chatClientBuilderProvider;
    }

    public boolean isAvailable() {
        return chatClientBuilderProvider.getIfAvailable() != null;
    }

    public <T> T generate(String systemPrompt, String userPrompt, Class<T> responseType) {
        ChatClient.Builder builder = chatClientBuilderProvider.getIfAvailable();
        if (builder == null) {
            throw new IllegalStateException("AI model is not configured.");
        }

        try {
            return builder.build()
                    .prompt()
                    .system(systemPrompt)
                    .user(userPrompt)
                    .call()
                    .entity(responseType);
        } catch (Exception ex) {
            log.error("AI generation failed: {}", ex.getMessage(), ex);
            throw new IllegalStateException("AI generation failed", ex);
        }
    }
}
