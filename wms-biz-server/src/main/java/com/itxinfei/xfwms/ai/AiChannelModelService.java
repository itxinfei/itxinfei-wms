package com.itxinfei.xfwms.ai;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.itxinfei.xfwms.common.base.SensitiveMask;
import com.itxinfei.xfwms.entity.AiChannelEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 从上游拉取模型列表。不同厂商的列表接口不统一：
 * OpenAI 兼容走 {base}/models；Anthropic 走 {base}/v1/models；Ollama 走 {base}/api/tags。
 * 失败不抛异常，管理页直接把上游错误展示给管理员，避免误以为保存失败。
 */
@Slf4j
@Service
public class AiChannelModelService {

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public Map<String, Object> fetch(AiChannelEntity channel) {
        Map<String, Object> result = new LinkedHashMap<>();
        long start = System.currentTimeMillis();
        try {
            String protocol = AiProviderCatalog.protocolOf(channel.getProvider(), channel.getProtocol());
            String baseUrl = normalizeBaseUrl(channel.getBaseUrl());
            String apiKey = channel.getApiKey() == null ? "" : channel.getApiKey().trim();
            boolean local = AiProviderCatalog.isLocal(channel.getProvider(), baseUrl);
            if (!StringUtils.hasText(baseUrl)) {
                return fail(result, "先填通道地址", start);
            }
            if (!StringUtils.hasText(apiKey) && !local) {
                return fail(result, "先填 API Key", start);
            }
            String endpoint = endpoint(baseUrl, protocol);
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(20))
                    .header("Accept", "application/json")
                    .GET();
            if (StringUtils.hasText(apiKey)) {
                if ("anthropic".equals(protocol)) {
                    request.header("x-api-key", apiKey);
                    request.header("anthropic-version", "2023-06-01");
                } else if ("azure".equals(protocol)) {
                    request.header("api-key", apiKey);
                    request.header("Authorization", "Bearer " + apiKey);
                } else {
                    request.header("Authorization", "Bearer " + apiKey);
                }
            }
            HttpResponse<String> response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
            String body = response.body() == null ? "" : response.body();
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String message = "HTTP " + response.statusCode() + "：" + body;
                return fail(result, SensitiveMask.text(truncate(message, 480)), start);
            }
            List<String> models = parseModels(body);
            result.put("ok", true);
            result.put("models", models);
            result.put("message", models.isEmpty() ? "上游没有返回模型列表，请手填模型 ID" : "已拉取 " + models.size() + " 个模型");
            result.put("costMs", System.currentTimeMillis() - start);
            return result;
        } catch (Exception e) {
            String message = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            log.info("AI 模型列表拉取失败: {}", SensitiveMask.text(message));
            return fail(result, SensitiveMask.text(truncate(message, 480)), start);
        }
    }

    private Map<String, Object> fail(Map<String, Object> result, String message, long start) {
        result.put("ok", false);
        result.put("models", List.of());
        result.put("message", message);
        result.put("costMs", System.currentTimeMillis() - start);
        return result;
    }

    private String endpoint(String baseUrl, String protocol) {
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        if ("anthropic".equals(protocol)) {
            if (base.endsWith("/v1")) {
                base = base.substring(0, base.length() - 3);
            }
            return base + "/v1/models";
        }
        if (base.endsWith("/models")) {
            return base;
        }
        return base + "/models";
    }

    private String normalizeBaseUrl(String raw) {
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
        return value;
    }

    private List<String> parseModels(String body) {
        if (!StringUtils.hasText(body)) {
            return List.of();
        }
        String trimmed = body.trim();
        Set<String> ids = new LinkedHashSet<>();
        if (trimmed.startsWith("[")) {
            JSONArray array = JSONUtil.parseArray(trimmed);
            collectArray(array, ids);
        } else {
            JSONObject root = JSONUtil.parseObj(trimmed);
            JSONArray data = root.getJSONArray("data");
            if (data == null) {
                data = root.getJSONArray("models");
            }
            if (data != null) {
                collectArray(data, ids);
            }
        }
        return ids.stream()
                .filter(StringUtils::hasText)
                .sorted(Comparator.comparing(String::toLowerCase))
                .limit(300)
                .toList();
    }

    private void collectArray(JSONArray array, Set<String> ids) {
        if (array == null) {
            return;
        }
        for (int i = 0; i < array.size(); i++) {
            Object item = array.get(i);
            if (item instanceof JSONObject obj) {
                String id = obj.getStr("id");
                if (!StringUtils.hasText(id)) {
                    id = obj.getStr("name");
                }
                if (StringUtils.hasText(id)) {
                    ids.add(id.trim());
                }
            } else if (item != null && StringUtils.hasText(String.valueOf(item))) {
                ids.add(String.valueOf(item).trim());
            }
        }
    }

    private String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
