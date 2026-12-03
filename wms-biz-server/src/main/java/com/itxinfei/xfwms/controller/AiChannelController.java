package com.itxinfei.xfwms.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.ai.AiChannelClientFactory;
import com.itxinfei.xfwms.ai.AiChannelModelService;
import com.itxinfei.xfwms.ai.AiChannelService;
import com.itxinfei.xfwms.ai.AiProviderCatalog;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.base.ErrorCode;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.base.SensitiveMask;
import com.itxinfei.xfwms.entity.AiChannelEntity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@RestController
@RequestMapping("/ai/channel")
@Tag(name = "AI 链路配置")
public class AiChannelController extends BaseController {

    private static final Set<String> PROTOCOLS = Set.of("openai", "anthropic", "azure");

    private final AiChannelService channelService;
    private final AiChannelClientFactory clientFactory;
    private final AiChannelModelService modelService;

    public AiChannelController(AiChannelService channelService,
                               AiChannelClientFactory clientFactory,
                               AiChannelModelService modelService) {
        this.channelService = channelService;
        this.clientFactory = clientFactory;
        this.modelService = modelService;
    }

    @Operation(summary = "AI 厂商预设")
    @GetMapping("/providers")
    public R<List<Map<String, Object>>> providers() {
        List<Map<String, Object>> list = new ArrayList<>();
        AiProviderCatalog.all().forEach(item -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", item.id());
            map.put("name", item.name());
            map.put("group", item.group());
            map.put("protocol", item.protocol());
            map.put("protocolLabel", AiProviderCatalog.protocolLabel(item.protocol()));
            map.put("baseUrl", item.baseUrl());
            map.put("defaultModel", item.defaultModel());
            map.put("modelHint", item.modelHint());
            map.put("keyHint", item.keyHint());
            map.put("docUrl", item.docUrl());
            map.put("note", item.note());
            map.put("modelFetch", item.modelFetch());
            map.put("local", item.local());
            list.add(map);
        });
        return success(list);
    }

    @Operation(summary = "AI 链路分页")
    @GetMapping("/page")
    public R<Page<Map<String, Object>>> page(@RequestParam Map<String, Object> data) {
        Page<AiChannelEntity> page = getPage();
        String name = data.get("like_name") == null ? null : String.valueOf(data.get("like_name"));
        IPage<AiChannelEntity> result = channelService.page(page, name);
        Page<Map<String, Object>> view = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        List<Map<String, Object>> records = new ArrayList<>();
        result.getRecords().forEach(item -> records.add(view(item)));
        view.setRecords(records);
        return success(view);
    }

    @Operation(summary = "新增 AI 链路")
    @PostMapping
    public R<Map<String, Object>> create(@RequestBody AiChannelEntity body) {
        AiChannelEntity entity = new AiChannelEntity();
        apply(entity, body, true);
        channelService.save(entity);
        return success(view(entity));
    }

    @Operation(summary = "修改 AI 链路")
    @PutMapping
    public R<Map<String, Object>> update(@RequestBody AiChannelEntity body) {
        if (body.getId() == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "缺少链路 id");
        }
        AiChannelEntity entity = requireFound(channelService.get(body.getId()));
        apply(entity, body, false);
        channelService.update(entity);
        clientFactory.invalidate(entity.getId());
        return success(view(entity));
    }

    @Operation(summary = "删除 AI 链路")
    @DeleteMapping
    public R<Void> delete(@RequestParam Long id) {
        requireFound(channelService.get(id));
        channelService.remove(id);
        clientFactory.invalidate(id);
        return success();
    }

    @Operation(summary = "测试 AI 链路")
    @PostMapping("/test")
    public R<Map<String, Object>> test(@RequestBody AiChannelEntity body) {
        Long id = body.getId();
        AiChannelEntity channel;
        if (id != null) {
            channel = requireFound(channelService.get(id));
        } else {
            channel = new AiChannelEntity();
            apply(channel, body, true);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        long start = System.currentTimeMillis();
        try {
            ChatClient client = clientFactory.transientClient(channel);
            String answer = client.prompt().user("只回复四个字：连接成功").call().content();
            if (id != null) {
                channelService.touch(id, "UP", null);
            }
            result.put("ok", true);
            result.put("message", "连接成功");
            result.put("answer", answer == null ? "" : answer.trim());
        } catch (Exception e) {
            String error = SensitiveMask.text(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
            if (error.length() > 480) {
                error = error.substring(0, 480);
            }
            if (id != null) {
                channelService.touch(id, "DOWN", error);
            }
            result.put("ok", false);
            result.put("message", error);
        }
        result.put("costMs", System.currentTimeMillis() - start);
        return success(result);
    }

    @Operation(summary = "拉取上游模型列表")
    @PostMapping("/models")
    public R<Map<String, Object>> models(@RequestBody AiChannelEntity body) {
        AiChannelEntity probe = new AiChannelEntity();
        AiChannelEntity stored = body.getId() == null ? null : channelService.get(body.getId());
        probe.setProvider(firstText(body.getProvider(), stored == null ? null : stored.getProvider()));
        probe.setProtocol(firstText(body.getProtocol(), stored == null ? null : stored.getProtocol()));
        probe.setBaseUrl(firstText(body.getBaseUrl(), stored == null ? null : stored.getBaseUrl()));
        probe.setApiKey(firstText(body.getApiKey(), stored == null ? null : stored.getApiKey()));
        probe.setModel(firstText(body.getModel(), stored == null ? null : stored.getModel()));
        return success(modelService.fetch(probe));
    }

    private void apply(AiChannelEntity target, AiChannelEntity input, boolean creating) {
        if (input.getName() != null) {
            target.setName(input.getName().trim());
        } else if (creating) {
            throw new BizException(ErrorCode.PARAM_INVALID, "通道名称不能为空");
        }
        String oldProvider = target.getProvider();
        if (input.getProvider() != null && StringUtils.hasText(input.getProvider())) {
            target.setProvider(input.getProvider().trim());
        } else if (creating) {
            target.setProvider("custom");
        }
        if (input.getProtocol() != null && StringUtils.hasText(input.getProtocol())) {
            target.setProtocol(input.getProtocol().trim().toLowerCase());
        } else if (creating) {
            target.setProtocol(AiProviderCatalog.protocolOf(target.getProvider(), null));
        } else if (StringUtils.hasText(target.getProvider()) && !Objects.equals(target.getProvider(), oldProvider)) {
            // 更新时只换厂商、没显式传协议，按新厂商预设推导，避免 anthropic 仍走 OpenAI
            target.setProtocol(AiProviderCatalog.protocolOf(target.getProvider(), null));
        }
        if (target.getProtocol() == null) {
            target.setProtocol(AiProviderCatalog.protocolOf(target.getProvider(), null));
        }
        if (input.getBaseUrl() != null) {
            target.setBaseUrl(input.getBaseUrl().trim());
        } else if (creating) {
            throw new BizException(ErrorCode.PARAM_INVALID, "通道地址不能为空");
        }
        if (input.getModel() != null) {
            target.setModel(input.getModel().trim());
        } else if (creating) {
            throw new BizException(ErrorCode.PARAM_INVALID, "模型 ID 不能为空");
        }
        if (input.getApiKey() != null && StringUtils.hasText(input.getApiKey())) {
            target.setApiKey(input.getApiKey().trim());
        } else if (creating && !StringUtils.hasText(target.getApiKey())
                && !AiProviderCatalog.isLocal(target.getProvider(), target.getBaseUrl())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "API Key 不能为空");
        }
        if (input.getPriority() != null) {
            target.setPriority(input.getPriority());
        } else if (creating) {
            target.setPriority(10);
        }
        if (input.getEnabled() != null) {
            target.setEnabled(input.getEnabled());
        } else if (creating) {
            target.setEnabled(true);
        }
        if (input.getTimeoutSeconds() != null) {
            target.setTimeoutSeconds(input.getTimeoutSeconds());
        } else if (creating) {
            target.setTimeoutSeconds(60);
        }
        if (input.getTemperature() != null) {
            target.setTemperature(input.getTemperature());
        } else if (creating) {
            target.setTemperature(new BigDecimal("0.20"));
        }
        if (input.getRemark() != null) {
            target.setRemark(input.getRemark());
        }
        if (creating) {
            target.setLastStatus("UNKNOWN");
        }
        validate(target);
    }

    private void validate(AiChannelEntity target) {
        if (!StringUtils.hasText(target.getName())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "通道名称不能为空");
        }
        if (!StringUtils.hasText(target.getBaseUrl())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "通道地址不能为空");
        }
        if (!target.getBaseUrl().startsWith("http://") && !target.getBaseUrl().startsWith("https://")) {
            throw new BizException(ErrorCode.PARAM_INVALID, "通道地址必须以 http:// 或 https:// 开头");
        }
        if (!StringUtils.hasText(target.getModel())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "模型 ID 不能为空");
        }
        if (target.getModel().length() > 128) {
            throw new BizException(ErrorCode.PARAM_INVALID, "模型 ID 不能超过 128 个字符");
        }
        if (!PROTOCOLS.contains(target.getProtocol())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "不支持的协议：" + target.getProtocol());
        }
        if (!StringUtils.hasText(target.getApiKey())
                && !AiProviderCatalog.isLocal(target.getProvider(), target.getBaseUrl())) {
            throw new BizException(ErrorCode.PARAM_INVALID, "API Key 不能为空");
        }
        if (target.getPriority() == null || target.getPriority() < 1 || target.getPriority() > 99) {
            throw new BizException(ErrorCode.PARAM_INVALID, "优先级只能是 1-99");
        }
        if (target.getTimeoutSeconds() == null || target.getTimeoutSeconds() < 5 || target.getTimeoutSeconds() > 300) {
            throw new BizException(ErrorCode.PARAM_INVALID, "超时时间只能是 5-300 秒");
        }
        if (target.getTemperature() == null
                || target.getTemperature().compareTo(BigDecimal.ZERO) < 0
                || target.getTemperature().compareTo(new BigDecimal("2")) > 0) {
            throw new BizException(ErrorCode.PARAM_INVALID, "温度只能是 0-2");
        }
    }

    private String firstText(String preferred, String fallback) {
        return StringUtils.hasText(preferred) ? preferred.trim() : fallback;
    }

    private Map<String, Object> view(AiChannelEntity entity) {
        String protocol = AiProviderCatalog.protocolOf(entity.getProvider(), entity.getProtocol());
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", entity.getId() == null ? null : String.valueOf(entity.getId()));
        map.put("name", entity.getName());
        map.put("provider", entity.getProvider());
        map.put("providerName", AiProviderCatalog.providerName(entity.getProvider()));
        map.put("protocol", protocol);
        map.put("protocolName", AiProviderCatalog.protocolLabel(protocol));
        map.put("baseUrl", entity.getBaseUrl());
        map.put("model", entity.getModel());
        map.put("priority", entity.getPriority());
        map.put("enabled", Boolean.TRUE.equals(entity.getEnabled()) ? 1 : 0);
        map.put("timeoutSeconds", entity.getTimeoutSeconds());
        map.put("temperature", entity.getTemperature());
        map.put("remark", entity.getRemark());
        map.put("apiKeyMasked", mask(entity));
        map.put("lastStatus", entity.getLastStatus() == null ? "UNKNOWN" : entity.getLastStatus());
        map.put("lastError", entity.getLastError());
        map.put("lastCheckedTime", entity.getLastCheckedTime() == null ? null : entity.getLastCheckedTime().toString());
        return map;
    }

    private String mask(AiChannelEntity entity) {
        String apiKey = entity.getApiKey();
        if (!StringUtils.hasText(apiKey)) {
            return AiProviderCatalog.isLocal(entity.getProvider(), entity.getBaseUrl()) ? "本地无需密钥" : "未配置";
        }
        if (apiKey.length() <= 8) {
            return "****";
        }
        return apiKey.substring(0, 4) + "****" + apiKey.substring(apiKey.length() - 4);
    }
}
