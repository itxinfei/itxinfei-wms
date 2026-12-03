package com.itxinfei.xfwms.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * AI 只在 ai.enabled=true 时装配模型，关闭时整条链路降级为 7001，不影响 WMS 主流程。
 */
@Configuration
@ConditionalOnProperty(prefix = "ai", name = "enabled", havingValue = "true")
public class AiConfig {

    @Bean
    public OpenAiChatModel openAiChatModel(AiProperties properties) {
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .apiKey(properties.getApiKey())
                .baseUrl(properties.getBaseUrl())
                .model(properties.getModel())
                .temperature(properties.getTemperature())
                .timeout(Duration.ofSeconds(Math.max(1, properties.getTimeoutSeconds())))
                .build();
        return OpenAiChatModel.builder()
                .options(options)
                .build();
    }

    @Bean
    public ChatClient chatClient(OpenAiChatModel chatModel) {
        return ChatClient.builder(chatModel).build();
    }
}
