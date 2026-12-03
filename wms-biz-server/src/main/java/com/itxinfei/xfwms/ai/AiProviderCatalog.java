package com.itxinfei.xfwms.ai;

import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 厂商预设。只放连接信息和协议，不放任何密钥。
 * 厂商模型名会变，defaultModel 只做示例，后台允许手填或从上游 /models 拉取。
 */
public final class AiProviderCatalog {

    public record Provider(
            String id,
            String name,
            String group,
            String protocol,
            String baseUrl,
            String defaultModel,
            String modelHint,
            String keyHint,
            String docUrl,
            String note,
            boolean modelFetch,
            boolean local
    ) {
    }

    private static final List<Provider> PROVIDERS = List.of(
            new Provider("openai", "OpenAI 官方", "官方直连", "openai",
                    "https://api.openai.com/v1", "gpt-4.1",
                    "示例：gpt-4.1 / gpt-4o / o4-mini，按账号可用模型填",
                    "sk-...", "https://platform.openai.com/api-keys",
                    "OpenAI 官方 Chat Completions 接口", true, false),
            new Provider("anthropic", "Anthropic Claude 官方", "官方直连", "anthropic",
                    "https://api.anthropic.com", "claude-sonnet-4-5",
                    "示例：claude-sonnet-4-5 / claude-opus-4-5，按控制台模型填",
                    "sk-ant-...", "https://console.anthropic.com/settings/keys",
                    "Claude 原生 Messages 协议；中转站若只兼容 OpenAI 格式，请把协议改成 OpenAI", true, false),
            new Provider("google", "Google Gemini 官方", "官方直连", "openai",
                    "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-2.5-flash",
                    "示例：gemini-2.5-flash / gemini-2.5-pro，按控制台模型填",
                    "AIza...", "https://aistudio.google.com/apikey",
                    "走 Google 官方 OpenAI 兼容层，不是 Gemini 原生 generateContent", true, false),
            new Provider("azure", "Azure OpenAI", "官方直连", "azure",
                    "https://{resource}.openai.azure.com/openai/v1", "",
                    "填 Azure 部署名，例如 gpt-4.1-deploy",
                    "Azure API Key", "https://learn.microsoft.com/azure/ai-services/openai/",
                    "使用 Azure v1 端点 + api-key 头；地址里的 {resource} 换成资源名", true, false),
            new Provider("xai", "xAI Grok", "官方直连", "openai",
                    "https://api.x.ai/v1", "grok-4.5",
                    "示例：grok-4.5 / grok-4.5-mini",
                    "xai-...", "https://console.x.ai/",
                    "OpenAI 兼容 Chat Completions", true, false),
            new Provider("mistral", "Mistral AI", "官方直连", "openai",
                    "https://api.mistral.ai/v1", "mistral-large-latest",
                    "示例：mistral-large-latest / mistral-small-latest",
                    "Mistral API Key", "https://console.mistral.ai/api-keys",
                    "OpenAI 兼容 Chat Completions", true, false),
            new Provider("groq", "Groq", "官方直连", "openai",
                    "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile",
                    "示例：llama-3.3-70b-versatile，按 Groq 模型列表填",
                    "gsk_...", "https://console.groq.com/keys",
                    "OpenAI 兼容，低延迟推理", true, false),
            new Provider("together", "Together AI", "官方直连", "openai",
                    "https://api.together.xyz/v1", "meta-llama/Llama-3.3-70B-Instruct-Turbo",
                    "填 Together 模型 ID，例如 meta-llama/Llama-3.3-70B-Instruct-Turbo",
                    "Together API Key", "https://api.together.xyz/settings/api-keys",
                    "OpenAI 兼容", true, false),
            new Provider("fireworks", "Fireworks AI", "官方直连", "openai",
                    "https://api.fireworks.ai/inference/v1", "accounts/fireworks/models/llama-v3p3-70b-instruct",
                    "填 Fireworks 模型路径",
                    "Fireworks API Key", "https://fireworks.ai/account/api-keys",
                    "OpenAI 兼容", true, false),
            new Provider("perplexity", "Perplexity", "官方直连", "openai",
                    "https://api.perplexity.ai", "sonar-pro",
                    "示例：sonar-pro / sonar",
                    "pplx-...", "https://www.perplexity.ai/settings/api",
                    "OpenAI 兼容，带联网检索", true, false),
            new Provider("cohere", "Cohere", "官方直连", "openai",
                    "https://api.cohere.ai/compatibility/v1", "command-r-plus",
                    "示例：command-r-plus / command-r",
                    "Cohere API Key", "https://dashboard.cohere.com/api-keys",
                    "走 Cohere 的 OpenAI 兼容层", true, false),
            new Provider("sambanova", "SambaNova", "官方直连", "openai",
                    "https://api.sambanova.ai/v1", "Meta-Llama-3.3-70B-Instruct",
                    "填 SambaNova 模型 ID",
                    "SambaNova API Key", "https://cloud.sambanova.ai/",
                    "OpenAI 兼容", true, false),
            new Provider("cerebras", "Cerebras", "官方直连", "openai",
                    "https://api.cerebras.ai/v1", "llama-3.3-70b",
                    "填 Cerebras 模型 ID，例如 llama-3.3-70b",
                    "Cerebras API Key", "https://cloud.cerebras.ai/",
                    "OpenAI 兼容", true, false),
            new Provider("novita", "Novita AI", "官方直连", "openai",
                    "https://api.novita.ai/v3/openai", "deepseek-v3.1",
                    "填 Novita 模型 ID",
                    "Novita API Key", "https://novita.ai/settings/key-management",
                    "OpenAI 兼容", true, false),

            new Provider("deepseek", "DeepSeek 深度求索", "国内厂商", "openai",
                    "https://api.deepseek.com/v1", "deepseek-chat",
                    "示例：deepseek-chat / deepseek-reasoner / deepseek-v4-flash",
                    "sk-...", "https://platform.deepseek.com/api_keys",
                    "OpenAI 兼容；推理模型也可走同一接口", true, false),
            new Provider("zhipu", "智谱 GLM", "国内厂商", "openai",
                    "https://open.bigmodel.cn/api/paas/v4", "glm-4.7",
                    "示例：glm-5.3 / glm-4.7，按开放平台模型填",
                    "智谱 API Key", "https://open.bigmodel.cn/usercenter/apikeys",
                    "OpenAI 兼容", true, false),
            new Provider("moonshot", "月之暗面 Kimi", "国内厂商", "openai",
                    "https://api.moonshot.cn/v1", "kimi-k2.5",
                    "示例：kimi-k3 / kimi-k2.5",
                    "sk-...", "https://platform.moonshot.cn/console/api-keys",
                    "OpenAI 兼容", true, false),
            new Provider("qwen", "阿里云百炼 Qwen", "国内厂商", "openai",
                    "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen3.5-plus",
                    "示例：qwen3.5-plus / qwen3.5-max",
                    "sk-...", "https://bailian.console.aliyun.com/",
                    "DashScope OpenAI 兼容模式", true, false),
            new Provider("ark", "火山方舟 Doubao", "国内厂商", "openai",
                    "https://ark.cn-beijing.volces.com/api/v3", "",
                    "填推理接入点 ID（ep-...），不是模型展示名",
                    "Ark API Key", "https://console.volcengine.com/ark",
                    "OpenAI 兼容；模型列里填接入点 ID", false, false),
            new Provider("baidu", "百度千帆 ERNIE", "国内厂商", "openai",
                    "https://qianfan.baidubce.com/v2", "ernie-5.0",
                    "示例：ernie-5.0，按千帆模型列表填",
                    "千帆 API Key", "https://console.bce.baidu.com/qianfan/",
                    "千帆 v2 OpenAI 兼容接口", true, false),
            new Provider("tencent", "腾讯混元", "国内厂商", "openai",
                    "https://api.hunyuan.cloud.tencent.com/v1", "hunyuan-turbos-latest",
                    "示例：hunyuan-turbos-latest / hunyuan-large",
                    "腾讯云 API Key", "https://console.cloud.tencent.com/hunyuan",
                    "OpenAI 兼容", true, false),
            new Provider("minimax", "MiniMax", "国内厂商", "openai",
                    "https://api.minimax.chat/v1", "MiniMax-M2.5",
                    "示例：MiniMax-M2.5 / MiniMax-Text-01",
                    "MiniMax API Key", "https://platform.minimaxi.com/",
                    "OpenAI 兼容", true, false),
            new Provider("stepfun", "阶跃星辰 StepFun", "国内厂商", "openai",
                    "https://api.stepfun.com/v1", "step-3.5",
                    "示例：step-3.5 / step-2-mini",
                    "StepFun API Key", "https://platform.stepfun.com/",
                    "OpenAI 兼容", true, false),
            new Provider("siliconflow", "硅基流动 SiliconFlow", "国内厂商", "openai",
                    "https://api.siliconflow.cn/v1", "deepseek-ai/DeepSeek-V3.2",
                    "示例：deepseek-ai/DeepSeek-V3.2 / Qwen/Qwen3.5-235B-A22B",
                    "sk-...", "https://cloud.siliconflow.cn/account/ak",
                    "聚合平台，OpenAI 兼容", true, false),
            new Provider("modelscope", "魔搭 ModelScope", "国内厂商", "openai",
                    "https://api-inference.modelscope.cn/v1", "Qwen/Qwen3.5-235B-A22B",
                    "填魔搭模型 ID，例如 Qwen/Qwen3.5-235B-A22B",
                    "ModelScope Token", "https://modelscope.cn/my/myaccesstoken",
                    "OpenAI 兼容推理服务", true, false),
            new Provider("baichuan", "百川智能", "国内厂商", "openai",
                    "https://api.baichuan-ai.com/v1", "Baichuan-M2",
                    "示例：Baichuan-M2 / Baichuan4",
                    "百川 API Key", "https://platform.baichuan-ai.com/",
                    "OpenAI 兼容", true, false),

            new Provider("openrouter", "OpenRouter", "聚合与中转", "openai",
                    "https://openrouter.ai/api/v1", "openrouter/free",
                    "免费模型可填 openrouter/free，或具体的 :free 模型 ID",
                    "sk-or-v1-...", "https://openrouter.ai/settings/keys",
                    "聚合平台；免费模型限流、排队，不建议生产 SLA", true, false),
            new Provider("hcnsec", "hcnsec 中转站", "聚合与中转", "openai",
                    "https://api.hcnsec.cn/v1", "",
                    "填站内模型 ID；如果站内有 Claude 原生接口，把协议改成 Anthropic",
                    "中转站 Key", "https://api.hcnsec.cn",
                    "已验证 /v1 路径可达；模型 ID 以站内文档为准", true, false),
            new Provider("newapi", "New API / One API", "聚合与中转", "openai",
                    "", "",
                    "填你自建网关的模型 ID",
                    "网关令牌", "https://docs.newapi.pro/",
                    "自建聚合网关，地址填网关的 /v1 根路径", true, false),
            new Provider("nvidia", "NVIDIA NIM", "聚合与中转", "openai",
                    "https://integrate.api.nvidia.com/v1", "meta/llama-3.3-70b-instruct",
                    "填 NIM 模型 ID",
                    "nvapi-...", "https://build.nvidia.com/",
                    "OpenAI 兼容", true, false),

            new Provider("ollama", "Ollama 本地", "本地与自建", "openai",
                    "http://127.0.0.1:11434/v1", "qwen3:8b",
                    "填本机已 pull 的模型名，例如 qwen3:8b",
                    "本地服务可留空", "https://ollama.com/",
                    "走 Ollama 的 OpenAI 兼容 /v1 路由；Key 可留空", true, true),
            new Provider("vllm", "vLLM 本地", "本地与自建", "openai",
                    "http://127.0.0.1:8000/v1", "",
                    "填 vLLM 启动时 --served-model-name 的模型名",
                    "本地服务可留空", "https://docs.vllm.ai/",
                    "OpenAI 兼容；Key 可留空", true, true),
            new Provider("lmstudio", "LM Studio 本地", "本地与自建", "openai",
                    "http://127.0.0.1:1234/v1", "",
                    "填 LM Studio 当前加载的模型名",
                    "本地服务可留空", "https://lmstudio.ai/",
                    "OpenAI 兼容；Key 可留空", true, true),
            new Provider("custom", "自定义 OpenAI 兼容", "自定义", "openai",
                    "", "",
                    "填任意 OpenAI 兼容 /v1 根地址和模型 ID",
                    "按上游要求", "",
                    "适合私有网关、公司内网模型和其他未列出的厂商", true, false)
    );

    private static final Map<String, Provider> BY_ID = new LinkedHashMap<>();
    private static final Map<String, String> PROTOCOL_LABELS = Map.of(
            "openai", "OpenAI Chat Completions",
            "anthropic", "Anthropic Messages",
            "azure", "Azure OpenAI"
    );

    static {
        PROVIDERS.forEach(item -> BY_ID.put(item.id(), item));
    }

    private AiProviderCatalog() {
    }

    public static List<Provider> all() {
        return PROVIDERS;
    }

    public static Provider get(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static String providerName(String id) {
        Provider provider = get(id);
        return provider == null ? (StringUtils.hasText(id) ? id : "自定义") : provider.name();
    }

    public static String protocolOf(String providerId, String protocol) {
        if (StringUtils.hasText(protocol)) {
            return protocol.trim().toLowerCase();
        }
        Provider provider = get(providerId);
        return provider == null ? "openai" : provider.protocol();
    }

    public static String protocolLabel(String protocol) {
        return PROTOCOL_LABELS.getOrDefault(protocol, protocol);
    }

    public static boolean isLocal(String providerId, String baseUrl) {
        Provider provider = get(providerId);
        if (provider != null && provider.local()) {
            return true;
        }
        if (!StringUtils.hasText(baseUrl)) {
            return false;
        }
        String value = baseUrl.toLowerCase();
        return value.contains("://127.0.0.1")
                || value.contains("://localhost")
                || value.contains("://[::1]");
    }
}
