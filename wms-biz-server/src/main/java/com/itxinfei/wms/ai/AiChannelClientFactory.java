package com.itxinfei.wms.ai;

import com.itxinfei.wms.common.base.BizException;
import com.itxinfei.wms.common.base.ErrorCode;
import com.itxinfei.wms.entity.AiChannelEntity;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 按通道配置构造 ChatClient。缓存按通道 id 存，编辑/启停后由上层 invalidate，
 * 下一次对话立刻用新 Key，不需要重启 biz。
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
        String apiKey = channel.getApiKey() == null ? "" : channel.getApiKey().trim();
        String model = channel.getModel() == null ? "" : channel.getModel().trim();
        String baseUrl = normalizeBaseUrl(channel.getBaseUrl());
        if (!StringUtils.hasText(apiKey) || !StringUtils.hasText(model) || !StringUtils.hasText(baseUrl)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "通道缺少地址、模型或 API Key");
        }
        if (!baseUrl.startsWith("http://") && !baseUrl.startsWith("https://")) {
            throw new BizException(ErrorCode.PARAM_INVALID, "通道地址必须以 http:// 或 https:// 开头");
        }
        BigDecimal temperature = channel.getTemperature() == null ? new BigDecimal("0.2") : channel.getTemperature();
        int timeout = channel.getTimeoutSeconds() == null ? 60 : Math.max(1, channel.getTimeoutSeconds());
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

    private String normalizeBaseUrl(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim();
        if (value.endsWith("/chat/completions")) {
            value = value.substring(0, value.length() - "/chat/completions".length());
        }
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private String signature(AiChannelEntity channel) {
        return String.join("|",
                normalizeBaseUrl(channel.getBaseUrl()),
                Objects.toString(channel.getModel(), ""),
                Objects.toString(channel.getApiKey(), ""),
                Objects.toString(channel.getTemperature(), ""),
                Objects.toString(channel.getTimeoutSeconds(), ""));
    }

    private record CachedClient(String signature, ChatClient client) {
    }
}
