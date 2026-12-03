package com.itxinfei.xfwms.ai;

import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.ErrorCode;
import com.itxinfei.xfwms.entity.AiChannelEntity;
import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 按通道配置构造 ChatClient。缓存按通道 id 存，编辑/启停后由上层 invalidate，
 * 下一次对话立刻用新 Key，不需要重启 biz。
 *
 * <p>协议族：OpenAI Chat Completions（含绝大多数国内厂商、OpenRouter、中转站、Ollama /v1）、
 * Anthropic Messages（Claude 原生）、Azure OpenAI（api-key 头）。</p>
 */
@Service
public class AiChannelClientFactory {

    private final Map<Long, CachedClient> cache = new ConcurrentHashMap<>();

    public ChatClient client(AiChannelEntity channel) {
        if (channel.getId() == null) {
            return build(channel);
        }
        String signature = signature(channel);
        CachedClient cached = cache.compute(channel.getId(), (id, old) -> {
            if (old != null && Objects.equals(old.signature(), signature)) {
                return old;
            }
            return new CachedClient(signature, build(channel));
        });
        return cached.client();
    }

    public ChatClient transientClient(AiChannelEntity channel) {
        return build(channel);
    }

    public void invalidate(Long id) {
        if (id != null) {
            cache.remove(id);
        }
    }

    private ChatClient build(AiChannelEntity channel) {
        String protocol = AiProviderCatalog.protocolOf(channel.getProvider(), channel.getProtocol());
        String apiKey = channel.getApiKey() == null ? "" : channel.getApiKey().trim();
        String model = channel.getModel() == null ? "" : channel.getModel().trim();
        String baseUrl = normalizeBaseUrl(channel.getBaseUrl(), protocol);
        boolean local = AiProviderCatalog.isLocal(channel.getProvider(), baseUrl);
        if (!StringUtils.hasText(model) || !StringUtils.hasText(baseUrl)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "通道缺少地址或模型");
        }
        if (!StringUtils.hasText(apiKey) && !local) {
            throw new BizException(ErrorCode.PARAM_INVALID, "通道缺少 API Key");
        }
        if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://")) {
            throw new BizException(ErrorCode.PARAM_INVALID, "通道地址必须以 http:// 或 https:// 开头");
        }
        try {
            URI.create(baseUrl);
        } catch (Exception e) {
            throw new BizException(ErrorCode.PARAM_INVALID, "通道地址不是合法 URL");
        }
        BigDecimal temperature = channel.getTemperature() == null ? new BigDecimal("0.2") : channel.getTemperature();
        int timeout = channel.getTimeoutSeconds() == null ? 60 : Math.max(1, channel.getTimeoutSeconds());

        return switch (protocol) {
            case "anthropic" -> buildAnthropic(baseUrl, apiKey, model, temperature, timeout);
            case "azure" -> buildAzure(baseUrl, apiKey, model, temperature, timeout);
            default -> buildOpenAi(baseUrl, StringUtils.hasText(apiKey) ? apiKey : "local", model, temperature, timeout);
        };
    }

    private ChatClient buildOpenAi(String baseUrl, String apiKey, String model,
                                   BigDecimal temperature, int timeout) {
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .model(model)
                .temperature(temperature.doubleValue())
                .timeout(Duration.ofSeconds(timeout))
                .build();
        OpenAiChatModel chatModel = OpenAiChatModel.builder()
                .options(options)
                .build();
        return ChatClient.builder(chatModel).build();
    }

    private ChatClient buildAzure(String baseUrl, String apiKey, String model,
                                  BigDecimal temperature, int timeout) {
        // Azure 认 api-key 头；同时保留 Bearer，兼容部分代理网关。
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .model(model)
                .temperature(temperature.doubleValue())
                .timeout(Duration.ofSeconds(timeout))
                .customHeaders(Map.of("api-key", apiKey))
                .build();
        OpenAiChatModel chatModel = OpenAiChatModel.builder()
                .options(options)
                .build();
        return ChatClient.builder(chatModel).build();
    }

    private ChatClient buildAnthropic(String baseUrl, String apiKey, String model,
                                      BigDecimal temperature, int timeout) {
        AnthropicChatOptions options = AnthropicChatOptions.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .model(model)
                // Anthropic 温度上限是 1，避免页面填 2 直接 400
                .temperature(Math.min(1.0, Math.max(0.0, temperature.doubleValue())))
                .timeout(Duration.ofSeconds(timeout))
                .build();
        AnthropicChatModel chatModel = AnthropicChatModel.builder()
                .options(options)
                .build();
        return ChatClient.builder(chatModel).build();
    }

    private String normalizeBaseUrl(String raw, String protocol) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim();
        if (value.endsWith("/chat/completions")) {
            value = value.substring(0, value.length() - "/chat/completions".length());
        }
        if (value.endsWith("/v1/messages")) {
            value = value.substring(0, value.length() - "/v1/messages".length());
        }
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        // Anthropic SDK 自己会拼 /v1/messages，用户误填 /v1 时去掉，避免 /v1/v1/messages
        if ("anthropic".equals(protocol) && value.endsWith("/v1")) {
            value = value.substring(0, value.length() - 3);
        }
        return value;
    }

    private String signature(AiChannelEntity channel) {
        String protocol = AiProviderCatalog.protocolOf(channel.getProvider(), channel.getProtocol());
        return String.join("|",
                Objects.toString(channel.getProvider(), ""),
                protocol,
                normalizeBaseUrl(channel.getBaseUrl(), protocol),
                Objects.toString(channel.getModel(), ""),
                Objects.toString(channel.getApiKey(), ""),
                Objects.toString(channel.getTemperature(), ""),
                Objects.toString(channel.getTimeoutSeconds(), ""));
    }

    private record CachedClient(String signature, ChatClient client) {
    }
}
