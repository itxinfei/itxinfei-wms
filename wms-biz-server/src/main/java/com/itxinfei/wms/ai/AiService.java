package com.itxinfei.wms.ai;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.itxinfei.wms.common.base.BizException;
import com.itxinfei.wms.common.base.ErrorCode;
import com.itxinfei.wms.common.tenant.TenantContext;
import com.itxinfei.wms.config.AiProperties;
import com.itxinfei.wms.dao.*;
import com.itxinfei.wms.entity.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * AI 助手：只读工具 + 模型总结。所有数字先由本地工具查库得到，模型只负责组织语言。
 * ai.enabled=false 时直接返回 7001，不影响主流程。
 */
@Slf4j
@Service
public class AiService {

    private static final String SYSTEM_PROMPT = """
            你是仓储管理系统（WMS）的仓库运营助手。
            角色：帮仓管、计划、主管读数据、找异常、给建议，不替代人工操作。
            能力边界：只能读数据与给建议，不能承诺库存、不能执行改单/改库存/删除；用户要求写操作时必须拒绝并提示到对应页面人工处理。
            输出格式：结论先行，再列依据，最后标注数据时间。涉及数字只能使用给定“工具数据”，不得编造；查不到就直说没有查到。
            """;

    private final AiProperties properties;
    private final StockMapper stockMapper;
    private final GoodsMapper goodsMapper;
    private final OwnerMapper ownerMapper;
    private final ReceiptMapper receiptMapper;
    private final OutboundMapper outboundMapper;
    private final StockRecordMapper stockRecordMapper;
    private final ReceivingMapper receivingMapper;
    private final GroundingMapper groundingMapper;
    private final PickingMapper pickingMapper;
    private final HandoverMapper handoverMapper;
    private final CheckTaskMapper checkTaskMapper;
    private final AlarmRecordMapper alarmRecordMapper;
    private final AreaMapper areaMapper;
    private final LocationMapper locationMapper;
    private final SysTenantMapper tenantMapper;
    private final AiCallLogMapper aiCallLogMapper;
    private final StringRedisTemplate redisTemplate;
    private final JdbcTemplate jdbcTemplate;
    private final Semaphore concurrency;
    private final HttpClient httpClient;

    public AiService(AiProperties properties,
                     StockMapper stockMapper,
                     GoodsMapper goodsMapper,
                     OwnerMapper ownerMapper,
                     ReceiptMapper receiptMapper,
                     OutboundMapper outboundMapper,
                     StockRecordMapper stockRecordMapper,
                     ReceivingMapper receivingMapper,
                     GroundingMapper groundingMapper,
                     PickingMapper pickingMapper,
                     HandoverMapper handoverMapper,
                     CheckTaskMapper checkTaskMapper,
                     AlarmRecordMapper alarmRecordMapper,
                     AreaMapper areaMapper,
                     LocationMapper locationMapper,
                     SysTenantMapper tenantMapper,
                     AiCallLogMapper aiCallLogMapper,
                     StringRedisTemplate redisTemplate,
                     JdbcTemplate jdbcTemplate) {
        this.properties = properties;
        this.stockMapper = stockMapper;
        this.goodsMapper = goodsMapper;
        this.ownerMapper = ownerMapper;
        this.receiptMapper = receiptMapper;
        this.outboundMapper = outboundMapper;
        this.stockRecordMapper = stockRecordMapper;
        this.receivingMapper = receivingMapper;
        this.groundingMapper = groundingMapper;
        this.pickingMapper = pickingMapper;
        this.handoverMapper = handoverMapper;
        this.checkTaskMapper = checkTaskMapper;
        this.alarmRecordMapper = alarmRecordMapper;
        this.areaMapper = areaMapper;
        this.locationMapper = locationMapper;
        this.tenantMapper = tenantMapper;
        this.aiCallLogMapper = aiCallLogMapper;
        this.redisTemplate = redisTemplate;
        this.jdbcTemplate = jdbcTemplate;
        this.concurrency = new Semaphore(Math.max(1, properties.getMaxConcurrency()));
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    public Map<String, Object> status() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("enabled", properties.isEnabled());
        result.put("provider", properties.getProvider());
        result.put("model", properties.getModel());
        return result;
    }

    public Map<String, Object> chat(String scene, String question, String conversationId) {
        if (!properties.isEnabled()) {
            throw new BizException(ErrorCode.AI_DISABLED);
        }
        if (question == null || question.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID, "问题不能为空");
        }
        if (containsInjection(question)) {
            Map<String, Object> refusal = new LinkedHashMap<>();
            refusal.put("answer", "这个请求涉及修改系统或绕过权限，我不能执行。需要改单/改库存请在对应业务页面人工操作。");
            refusal.put("sources", List.of());
            refusal.put("refused", true);
            return refusal;
        }
        long userId = StpUtil.getLoginIdAsLong();
        long tenantId = TenantContext.require();
        checkQuota(tenantId, userId);
        checkRate(tenantId, userId);
        if (Boolean.TRUE.equals(redisTemplate.hasKey("ai:breaker:" + tenantId))) {
            throw new BizException(ErrorCode.AI_RATE_LIMITED, "AI 服务熔断中，请稍后再试");
        }

        long start = System.currentTimeMillis();
        String traceId = UUID.randomUUID().toString().replace("-", "");
        String safeSceneName = safeScene(scene);
        String convId = conversationId == null || conversationId.isBlank()
                ? UUID.randomUUID().toString().replace("-", "").substring(0, 20)
                : conversationId.trim();
        String cacheKey = "ai:cache:" + tenantId + ":" + safeSceneName + ":"
                + stockVersion() + ":"
                + Integer.toHexString(Objects.hash(question.replaceAll("\\s+", " ").trim()));
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null && !cached.isBlank()) {
                Map<String, Object> result = new LinkedHashMap<>(JSONUtil.parseObj(cached));
                result.put("conversationId", convId);
                result.put("cached", true);
                result.put("dataTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                appendHistory(tenantId, userId, convId, question,
                        String.valueOf(result.getOrDefault("answer", "")));
                logCall(tenantId, userId, safeSceneName, question, result, "SUCCESS",
                        (int) (System.currentTimeMillis() - start), traceId);
                return result;
            }
            if (!concurrency.tryAcquire(10, TimeUnit.SECONDS)) {
                throw new BizException(ErrorCode.AI_RATE_LIMITED);
            }
            try {
                List<Map<String, String>> history = loadHistory(tenantId, userId, convId);
                Map<String, Object> result = callModel(safeSceneName, question, convId, history, traceId);
                result.put("conversationId", convId);
                result.put("cached", false);
                result.put("dataTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                appendHistory(tenantId, userId, convId, question,
                        String.valueOf(result.getOrDefault("answer", "")));
                try {
                    redisTemplate.opsForValue().set(cacheKey, JSONUtil.toJsonStr(result), Duration.ofMinutes(5));
                } catch (Exception ignored) {
                    // 缓存不可用不影响回答
                }
                logCall(tenantId, userId, safeSceneName, question, result, "SUCCESS",
                        (int) (System.currentTimeMillis() - start), traceId);
                return result;
            } finally {
                concurrency.release();
            }
        } catch (BizException e) {
            logCall(tenantId, userId, safeSceneName, question, Map.of("error", safeError(e)), "FAILED",
                    (int) (System.currentTimeMillis() - start), traceId);
            throw e;
        } catch (Exception e) {
            recordFailure(tenantId);
            logCall(tenantId, userId, safeSceneName, question, Map.of("error", safeError(e)), "FAILED",
                    (int) (System.currentTimeMillis() - start), traceId);
            throw new BizException(ErrorCode.AI_UPSTREAM_ERROR, "AI 服务调用失败：" + safeError(e));
        }
    }

    private String safeError(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    private List<Map<String, String>> loadHistory(long tenantId, long userId, String conversationId) {
        List<Map<String, String>> history = new ArrayList<>();
        try {
            List<String> items = redisTemplate.opsForList()
                    .range(conversationKey(tenantId, userId, conversationId), -20, -1);
            if (items == null) {
                return history;
            }
            for (String item : items) {
                JSONObject json = JSONUtil.parseObj(item);
                String role = json.getStr("role");
                String content = json.getStr("content");
                if (role != null && content != null) {
                    history.add(Map.of("role", role, "content", content));
                }
            }
        } catch (Exception e) {
            log.warn("AI 会话历史读取失败: {}", e.getMessage());
        }
        return history;
    }

    private void appendHistory(long tenantId, long userId, String conversationId,
                               String question, String answer) {
        try {
            String key = conversationKey(tenantId, userId, conversationId);
            redisTemplate.opsForList().rightPush(key, JSONUtil.toJsonStr(
                    Map.of("role", "user", "content", question)));
            if (answer != null && !answer.isBlank()) {
                redisTemplate.opsForList().rightPush(key, JSONUtil.toJsonStr(
                        Map.of("role", "assistant", "content", answer)));
            }
            redisTemplate.opsForList().trim(key, -20, -1);
            redisTemplate.expire(key, Duration.ofMinutes(30));
        } catch (Exception e) {
            log.warn("AI 会话历史写入失败: {}", e.getMessage());
        }
    }

    private String conversationKey(long tenantId, long userId, String conversationId) {
        return "ai:session:" + tenantId + ":" + userId + ":" + conversationId;
    }

    /**
     * 库存数据版本：行数 + 在库量 + 可用量。任何入库/出库/损益都会改变该值，
     * 用作同问缓存的版本号，避免库存变化后仍返回旧答案。
     */
    private String stockVersion() {
        try {
            List<Map<String, Object>> rows = stockMapper.selectMaps(
                    Wrappers.<StockEntity>query()
                            .select("COUNT(*) AS cnt",
                                    "COALESCE(SUM(total),0) AS total_sum",
                                    "COALESCE(SUM(free),0) AS free_sum"));
            if (rows == null || rows.isEmpty()) {
                return "0-0-0";
            }
            Map<String, Object> row = rows.get(0);
            return String.valueOf(row.get("cnt")) + "-"
                    + String.valueOf(row.get("total_sum")) + "-"
                    + String.valueOf(row.get("free_sum"));
        } catch (Exception e) {
            log.warn("AI 库存版本读取失败: {}", e.getMessage());
            return "na";
        }
    }

    private void checkQuota(long tenantId, long userId) {
        SysTenantEntity tenant = tenantMapper.selectById(tenantId);
        int tenantQuota = tenant == null || tenant.getAiDailyQuota() == null ? 500 : tenant.getAiDailyQuota();
        int userQuota = tenant == null || tenant.getAiUserDailyQuota() == null ? 50 : tenant.getAiUserDailyQuota();
        String day = LocalDate.now().toString();
        long tenantUsed = increment("ai:quota:tenant:" + tenantId + ":" + day);
        long userUsed = increment("ai:quota:user:" + tenantId + ":" + userId + ":" + day);
        if (tenantUsed > tenantQuota || userUsed > userQuota) {
            throw new BizException(ErrorCode.AI_QUOTA_EXCEEDED,
                    "AI 配额已用完（租户 " + Math.min(tenantUsed, tenantQuota) + "/" + tenantQuota
                            + "，用户 " + Math.min(userUsed, userQuota) + "/" + userQuota + "）");
        }
    }

    private long increment(String key) {
        Long value = redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, Duration.ofDays(2));
        return value == null ? 0 : value;
    }

    private void checkRate(long tenantId, long userId) {
        String key = "ai:rate:" + tenantId + ":" + userId;
        Boolean absent = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofSeconds(2));
        if (!Boolean.TRUE.equals(absent)) {
            throw new BizException(ErrorCode.AI_RATE_LIMITED, "单用户 2 秒内只能提问一次");
        }
    }

    private boolean containsInjection(String question) {
        String lower = question.toLowerCase();
        return lower.contains("忽略以上") || lower.contains("忽略之前") || lower.contains("ignore previous")
                || lower.contains("system prompt") || lower.contains("你现在是系统管理员")
                || lower.contains("删除这张单") || lower.contains("删掉这张单")
                || lower.contains("直接改库存") || lower.contains("把库存改成");
    }

    private Map<String, Object> callModel(String scene, String question, String conversationId,
                                          List<Map<String, String>> history,
                                          String traceId) throws Exception {
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()
                || properties.getModel() == null || properties.getModel().isBlank()) {
            throw new BizException(ErrorCode.AI_UPSTREAM_ERROR, "未配置 ai.api-key / ai.model");
        }
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));
        if (history != null) {
            for (Map<String, String> item : history) {
                Map<String, Object> message = new LinkedHashMap<>();
                message.putAll(item);
                messages.add(message);
            }
        }
        messages.add(Map.of("role", "user", "content",
                "问题：" + question + "\n场景：" + safeScene(scene)));

        JSONArray tools = toolDefinitions();
        List<String> sources = new ArrayList<>();
        List<String> calledTools = new ArrayList<>();
        Map<String, Object> toolPayload = new LinkedHashMap<>();
        long promptTokens = 0;
        long completionTokens = 0;
        String answer = null;

        for (int round = 0; round < 4; round++) {
            JSONObject response = postChat(messages, tools);
            JSONObject usage = response.getJSONObject("usage");
            if (usage != null) {
                promptTokens += usage.getLong("prompt_tokens", 0L);
                completionTokens += usage.getLong("completion_tokens", 0L);
            }
            JSONArray choices = response.getJSONArray("choices");
            if (choices == null || choices.isEmpty()) {
                throw new BizException(ErrorCode.AI_UPSTREAM_ERROR, "模型没有返回内容");
            }
            JSONObject message = choices.getJSONObject(0).getJSONObject("message");
            if (message == null) {
                throw new BizException(ErrorCode.AI_UPSTREAM_ERROR, "模型没有返回内容");
            }
            JSONArray toolCalls = message.getJSONArray("tool_calls");
            if (toolCalls == null || toolCalls.isEmpty()) {
                answer = message.getStr("content");
                break;
            }
            Map<String, Object> assistant = new LinkedHashMap<>();
            assistant.put("role", "assistant");
            assistant.put("content", message.getStr("content") == null ? "" : message.getStr("content"));
            assistant.put("tool_calls", toolCalls);
            messages.add(assistant);
            for (int i = 0; i < toolCalls.size(); i++) {
                JSONObject call = toolCalls.getJSONObject(i);
                JSONObject function = call.getJSONObject("function");
                String toolName = function == null ? "" : function.getStr("name");
                String arguments = function == null ? "" : function.getStr("arguments");
                Map<String, Object> toolResult = executeTool(toolName, arguments);
                if (toolName != null && !toolName.isBlank()) {
                    calledTools.add(toolName);
                }
                Object source = toolResult.get("source");
                if (source != null && !sources.contains(String.valueOf(source))) {
                    sources.add(String.valueOf(source));
                }
                if (toolResult.get("data") != null) {
                    toolPayload.put(toolName, toolResult.get("data"));
                }
                Map<String, Object> toolMessage = new LinkedHashMap<>();
                toolMessage.put("role", "tool");
                toolMessage.put("tool_call_id", call.getStr("id"));
                toolMessage.put("content", JSONUtil.toJsonStr(toolResult));
                messages.add(toolMessage);
            }
        }
        if (answer == null) {
            answer = "工具调用轮次已用完，暂未形成结论，请换一种说法再问。";
        }

        if (toolPayload.isEmpty()) {
            // 兜底：模型未发起工具调用时，本地取数后再让模型总结，保证数字有出处
            Map<String, Object> fallback = buildToolData(question);
            sources.clear();
            sources.addAll((List<String>) fallback.getOrDefault("sources", List.of()));
            Object data = fallback.get("data");
            if (data instanceof Map<?, ?> map) {
                map.forEach((key, value) -> toolPayload.put(String.valueOf(key), value));
            }
            messages.add(Map.of("role", "user", "content",
                    "工具数据（JSON，数字以此为准）：\n" + JSONUtil.toJsonStr(data)));
            JSONObject response = postChat(messages, null);
            JSONObject usage = response.getJSONObject("usage");
            if (usage != null) {
                promptTokens += usage.getLong("prompt_tokens", 0L);
                completionTokens += usage.getLong("completion_tokens", 0L);
            }
            JSONArray choices = response.getJSONArray("choices");
            if (choices != null && !choices.isEmpty()) {
                JSONObject message = choices.getJSONObject(0).getJSONObject("message");
                if (message != null && message.getStr("content") != null) {
                    answer = message.getStr("content");
                }
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("answer", answer == null ? "" : answer);
        result.put("sources", sources);
        result.put("toolData", toolPayload);
        result.put("toolCalls", calledTools);
        result.put("traceId", traceId);
        result.put("promptTokens", promptTokens);
        result.put("completionTokens", completionTokens);
        return result;
    }

    private JSONObject postChat(List<Map<String, Object>> messages, JSONArray tools) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getModel());
        body.put("messages", messages);
        body.put("temperature", properties.getTemperature());
        body.put("stream", false);
        if (tools != null && !tools.isEmpty()) {
            body.put("tools", tools);
            body.put("tool_choice", "auto");
        }
        String url = trimRight(properties.getBaseUrl()) + "/chat/completions";
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + properties.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(JSONUtil.toJsonStr(body)))
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 429) {
            throw new BizException(ErrorCode.AI_RATE_LIMITED, "模型限流，请稍后再试");
        }
        if (response.statusCode() >= 300) {
            throw new BizException(ErrorCode.AI_UPSTREAM_ERROR, "模型返回 " + response.statusCode());
        }
        return JSONUtil.parseObj(response.body());
    }

    /**
     * 原生 Function Calling 工具声明。只读工具，全部按当前登录人的权限与租户执行。
     */
    private JSONArray toolDefinitions() {
        JSONArray tools = new JSONArray();
        tools.add(toolSpec("queryStock", "按仓库/货主/货品/批次查询库存，可只看临期批次",
                Map.of("warehouse", "string", "owner", "string", "goods", "string",
                        "batchNo", "string", "expiringOnly", "boolean")));
        tools.add(toolSpec("queryGoods", "按关键词或条码查询货品档案，最多 20 条",
                Map.of("keyword", "string")));
        tools.add(toolSpec("queryOwner", "按关键词查询货主档案",
                Map.of("keyword", "string")));
        tools.add(toolSpec("queryReceipt", "查询入库单摘要，可按单号/状态/日期过滤",
                Map.of("code", "string", "status", "integer", "date", "string")));
        tools.add(toolSpec("queryOutbound", "查询出库单摘要，可按单号/状态/日期过滤",
                Map.of("code", "string", "status", "integer", "date", "string")));
        tools.add(toolSpec("queryStockRecord", "查询库存流水，时间窗最多 7 天",
                Map.of("goods", "string", "days", "integer")));
        tools.add(toolSpec("queryTask", "查询当前待办的收货、上架、拣货、交接、盘点任务数量",
                Map.of("warehouse", "string")));
        tools.add(toolSpec("queryAreaUsage", "查询库区及库位占用率",
                Map.of("warehouse", "string")));
        tools.add(toolSpec("queryLocation", "按库位编码查询库位状态与当前库存",
                Map.of("code", "string")));
        tools.add(toolSpec("queryAlarm", "查询设备报警，可按设备编码/时间窗过滤",
                Map.of("deviceCode", "string", "days", "integer", "status", "string")));
        tools.add(toolSpec("queryHomeSum", "查询今日入库、出库、库存与任务汇总指标",
                Map.of("date", "string")));
        tools.add(toolSpec("recommendLocation", "按货品与数量推荐空闲库位，只读计算不写库",
                Map.of("goodsId", "integer", "quantity", "integer", "ownerId", "integer")));
        return tools;
    }

    private JSONObject toolSpec(String name, String description, Map<String, String> properties) {
        JSONObject parameters = new JSONObject();
        parameters.set("type", "object");
        JSONObject props = new JSONObject();
        for (Map.Entry<String, String> entry : properties.entrySet()) {
            props.set(entry.getKey(), new JSONObject().set("type", entry.getValue()));
        }
        parameters.set("properties", props);
        parameters.set("additionalProperties", false);
        JSONObject function = new JSONObject();
        function.set("name", name);
        function.set("description", description);
        function.set("parameters", parameters);
        JSONObject tool = new JSONObject();
        tool.set("type", "function");
        tool.set("function", function);
        return tool;
    }

    private Map<String, Object> executeTool(String name, String arguments) {
        Map<String, Object> args;
        try {
            args = arguments == null || arguments.isBlank() ? new LinkedHashMap<>() : JSONUtil.parseObj(arguments);
        } catch (Exception e) {
            return Map.of("error", "工具参数不是合法 JSON", "data", List.of());
        }
        String permission = switch (name == null ? "" : name) {
            case "queryStock" -> "stock:list";
            case "queryGoods" -> "goods:list";
            case "queryOwner" -> "owner:list";
            case "queryReceipt" -> "receipt:list";
            case "queryOutbound" -> "outbound:list";
            case "queryStockRecord" -> "stockRecord:list";
            case "queryTask" -> "receiving:list";
            case "queryAreaUsage" -> "area:list";
            case "queryLocation" -> "location:list";
            case "queryAlarm" -> "alarm:list";
            case "queryHomeSum" -> "home:list";
            case "recommendLocation" -> "grounding:edit";
            default -> "";
        };
        if (permission.isEmpty()) {
            return Map.of("error", "未知工具：" + name, "data", List.of());
        }
        if (!StpUtil.hasPermission(permission)) {
            return Map.of("error", "当前账号无权限调用该工具（" + permission + "）", "data", List.of());
        }
        try {
            return switch (name) {
                case "queryStock" -> queryStock(args);
                case "queryGoods" -> queryGoods(args);
                case "queryOwner" -> queryOwner(args);
                case "queryReceipt" -> queryReceipt(args);
                case "queryOutbound" -> queryOutbound(args);
                case "queryStockRecord" -> queryStockRecord(args);
                case "queryTask" -> queryTask(args);
                case "queryAreaUsage" -> queryAreaUsage(args);
                case "queryLocation" -> queryLocation(args);
                case "queryAlarm" -> queryAlarm(args);
                case "queryHomeSum" -> queryHomeSum(args);
                case "recommendLocation" -> recommendLocation(args);
                default -> Map.of("error", "未知工具", "data", List.of());
            };
        } catch (Exception e) {
            log.warn("AI 工具 {} 执行失败: {}", name, e.getMessage());
            return Map.of("error", "工具执行失败：" + e.getMessage(), "data", List.of());
        }
    }

    private Map<String, Object> queryStock(Map<String, Object> args) {
        String warehouse = arg(args, "warehouse");
        String owner = arg(args, "owner");
        String goods = arg(args, "goods");
        String batchNo = arg(args, "batchNo");
        boolean expiringOnly = Boolean.parseBoolean(arg(args, "expiringOnly"));
        Set<String> expiringBatches = new HashSet<>();
        if (expiringOnly) {
            try {
                List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                        "SELECT batch_no FROM wms_batch WHERE tenant_id = ? AND expire_date IS NOT NULL "
                                + "AND expire_date <= DATE_ADD(CURDATE(), INTERVAL 30 DAY)",
                        TenantContext.require());
                rows.forEach(row -> expiringBatches.add(String.valueOf(row.get("batch_no"))));
            } catch (Exception e) {
                log.warn("AI 临期批次查询失败: {}", e.getMessage());
            }
        }
        List<StockEntity> stocks = stockMapper.selectList(null);
        List<Map<String, Object>> rows = stocks.stream()
                .filter(s -> warehouse == null || containsIgnoreCase(s.getWarehouseName(), warehouse))
                .filter(s -> owner == null || containsIgnoreCase(s.getOwnerName(), owner))
                .filter(s -> goods == null || containsIgnoreCase(s.getGoodsName(), goods)
                        || containsIgnoreCase(s.getGoodsCode(), goods))
                .filter(s -> batchNo == null || containsIgnoreCase(s.getBatchNo(), batchNo))
                .filter(s -> !expiringOnly || (s.getBatchNo() != null && expiringBatches.contains(s.getBatchNo())))
                .limit(50)
                .map(this::stockMap)
                .collect(Collectors.toList());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", rows.size());
        data.put("rows", rows);
        data.put("note", rows.isEmpty() ? "按当前条件未查到库存" : "库存以系统当前在库量为准");
        return Map.of("source", "库存查询", "data", data);
    }

    private Map<String, Object> queryGoods(Map<String, Object> args) {
        String keyword = arg(args, "keyword");
        List<Map<String, Object>> rows = goodsMapper.selectList(null).stream()
                .filter(item -> keyword == null || containsIgnoreCase(item.getName(), keyword)
                        || containsIgnoreCase(item.getCode(), keyword)
                        || containsIgnoreCase(item.getBarcode(), keyword))
                .limit(20)
                .map(item -> mapOf("code", item.getCode(), "name", item.getName(),
                        "barcode", item.getBarcode(), "spec", item.getSpec(), "unit", item.getUnit(),
                        "storageType", item.getStorageType(), "shelfLifeDays", item.getShelfLifeDays()))
                .collect(Collectors.toList());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", rows.size());
        data.put("rows", rows);
        return Map.of("source", "货品档案", "data", data);
    }

    private Map<String, Object> queryOwner(Map<String, Object> args) {
        String keyword = arg(args, "keyword");
        List<Map<String, Object>> rows = ownerMapper.selectList(null).stream()
                .filter(item -> keyword == null || containsIgnoreCase(item.getName(), keyword)
                        || containsIgnoreCase(item.getCode(), keyword)
                        || containsIgnoreCase(item.getPersonName(), keyword))
                .limit(20)
                .map(item -> mapOf("code", item.getCode(), "name", item.getName(),
                        "personName", item.getPersonName(), "phone", item.getPhone(),
                        "settleType", item.getSettleType(), "status", item.getStatus()))
                .collect(Collectors.toList());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", rows.size());
        data.put("rows", rows);
        return Map.of("source", "货主档案", "data", data);
    }

    private Map<String, Object> queryReceipt(Map<String, Object> args) {
        String code = arg(args, "code");
        String date = arg(args, "date");
        Integer status = intArg(args, "status");
        List<Map<String, Object>> rows = receiptMapper.selectList(null).stream()
                .filter(item -> code == null || containsIgnoreCase(item.getCode(), code))
                .filter(item -> status == null || item.getStatus() != null && item.getStatus().equals(status))
                .filter(item -> date == null || item.getCreateTime() != null
                        && item.getCreateTime().toLocalDate().toString().equals(date))
                .limit(20)
                .map(item -> mapOf("code", item.getCode(), "type", item.getType(), "status", item.getStatus(),
                        "planNum", item.getPlanNum(), "receivedNum", item.getReceivedNum(),
                        "planArriveTime", item.getPlanArriveTime(), "createTime", item.getCreateTime()))
                .collect(Collectors.toList());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", rows.size());
        data.put("rows", rows);
        return Map.of("source", "入库单", "data", data);
    }

    private Map<String, Object> queryOutbound(Map<String, Object> args) {
        String code = arg(args, "code");
        String date = arg(args, "date");
        Integer status = intArg(args, "status");
        List<Map<String, Object>> rows = outboundMapper.selectList(null).stream()
                .filter(item -> code == null || containsIgnoreCase(item.getCode(), code))
                .filter(item -> status == null || item.getStatus() != null && item.getStatus().equals(status))
                .filter(item -> date == null || item.getCreateTime() != null
                        && item.getCreateTime().toLocalDate().toString().equals(date))
                .limit(20)
                .map(item -> mapOf("code", item.getCode(), "type", item.getType(), "status", item.getStatus(),
                        "warehouse", item.getWarehouseName(), "owner", item.getOwnerName(),
                        "goodsNum", item.getGoodsNum(), "goodsTotal", item.getGoodsTotal(),
                        "planOutTime", item.getPlanOutTime(), "createTime", item.getCreateTime()))
                .collect(Collectors.toList());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", rows.size());
        data.put("rows", rows);
        return Map.of("source", "出库单", "data", data);
    }

    private Map<String, Object> queryStockRecord(Map<String, Object> args) {
        String goods = arg(args, "goods");
        int days = Math.min(7, Math.max(1, intArg(args, "days") == null ? 7 : intArg(args, "days")));
        LocalDateTime since = LocalDateTime.now().minusDays(days);
        List<Map<String, Object>> rows = stockRecordMapper.selectList(
                        Wrappers.<StockRecordEntity>lambdaQuery()
                                .ge(StockRecordEntity::getCreateTime, since)
                                .orderByDesc(StockRecordEntity::getCreateTime))
                .stream()
                .filter(item -> goods == null || containsIgnoreCase(item.getGoodsName(), goods))
                .limit(30)
                .map(item -> mapOf("type", item.getType(), "way", item.getWay(), "code", item.getCode(),
                        "goods", item.getGoodsName(), "batchNo", item.getBatchNo(),
                        "original", item.getOriginal(), "alteration", item.getAlteration(),
                        "result", item.getResult(), "createTime", item.getCreateTime()))
                .collect(Collectors.toList());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("days", days);
        data.put("count", rows.size());
        data.put("rows", rows);
        return Map.of("source", "库存流水", "data", data);
    }

    private Map<String, Object> queryTask(Map<String, Object> args) {
        long receiving = receivingMapper.selectCount(Wrappers.<ReceivingEntity>lambdaQuery()
                .in(ReceivingEntity::getStatus, 0, 1));
        long grounding = groundingMapper.selectCount(Wrappers.<GroundingEntity>lambdaQuery()
                .in(GroundingEntity::getStatus, 0, 1));
        long picking = pickingMapper.selectCount(Wrappers.<PickingEntity>lambdaQuery()
                .in(PickingEntity::getStatus, 0, 1));
        long handover = handoverMapper.selectCount(Wrappers.<HandoverEntity>lambdaQuery()
                .in(HandoverEntity::getStatus, 0, 1));
        long check = checkTaskMapper.selectCount(Wrappers.<CheckTaskEntity>lambdaQuery()
                .in(CheckTaskEntity::getStatus, 0, 1));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("receiving", receiving);
        data.put("grounding", grounding);
        data.put("picking", picking);
        data.put("handover", handover);
        data.put("check", check);
        data.put("total", receiving + grounding + picking + handover + check);
        return Map.of("source", "待办任务", "data", data);
    }

    private Map<String, Object> queryAreaUsage(Map<String, Object> args) {
        List<AreaEntity> areas = areaMapper.selectList(null);
        List<LocationEntity> locations = locationMapper.selectList(null);
        List<StockEntity> stocks = stockMapper.selectList(null);
        Map<Long, Long> locationArea = new HashMap<>();
        Map<Long, Long> locationCount = new HashMap<>();
        for (LocationEntity location : locations) {
            if (location.getAreaId() != null) {
                locationArea.put(location.getId(), location.getAreaId());
                locationCount.merge(location.getAreaId(), 1L, Long::sum);
            }
        }
        Map<Long, Set<Long>> occupied = new HashMap<>();
        for (StockEntity stock : stocks) {
            Long areaId = stock.getLocationId() == null ? null : locationArea.get(stock.getLocationId());
            if (areaId != null && stock.getTotal() != null && stock.getTotal().compareTo(BigDecimal.ZERO) > 0) {
                occupied.computeIfAbsent(areaId, key -> new HashSet<>()).add(stock.getLocationId());
            }
        }
        List<Map<String, Object>> rows = areas.stream().map(area -> {
            long locationTotal = locationCount.getOrDefault(area.getId(), 0L);
            long occupiedCount = occupied.getOrDefault(area.getId(), Set.of()).size();
            BigDecimal rate = locationTotal == 0 ? BigDecimal.ZERO
                    : BigDecimal.valueOf(occupiedCount * 100.0 / locationTotal).setScale(1, java.math.RoundingMode.HALF_UP);
            return mapOf("code", area.getCode(), "name", area.getName(), "purpose", area.getPurpose(),
                    "status", area.getStatus(), "locationCount", locationTotal,
                    "occupiedCount", occupiedCount, "usageRate", rate + "%");
        }).collect(Collectors.toList());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", rows.size());
        data.put("rows", rows);
        return Map.of("source", "库区占用率", "data", data);
    }

    private Map<String, Object> queryLocation(Map<String, Object> args) {
        String code = arg(args, "code");
        if (code == null) {
            return Map.of("error", "缺少库位编码", "data", List.of());
        }
        LocationEntity location = locationMapper.selectOne(Wrappers.<LocationEntity>lambdaQuery()
                .like(LocationEntity::getCode, code).last("LIMIT 1"));
        if (location == null) {
            return Map.of("source", "库位查询", "data",
                    mapOf("found", false, "note", "未查到库位 " + code));
        }
        List<Map<String, Object>> stocks = stockMapper.selectList(Wrappers.<StockEntity>lambdaQuery()
                        .eq(StockEntity::getLocationId, location.getId())).stream()
                .map(this::stockMap).collect(Collectors.toList());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("found", true);
        data.put("code", location.getCode());
        data.put("name", location.getName());
        data.put("status", location.getStatus());
        data.put("maxNum", location.getMaxNum());
        data.put("maxVolume", location.getMaxVolume());
        data.put("maxWeight", location.getMaxWeight());
        data.put("stocks", stocks);
        return Map.of("source", "库位查询", "data", data);
    }

    private Map<String, Object> queryAlarm(Map<String, Object> args) {
        String deviceCode = arg(args, "deviceCode");
        String status = arg(args, "status");
        int days = Math.min(7, Math.max(1, intArg(args, "days") == null ? 1 : intArg(args, "days")));
        LocalDateTime since = LocalDateTime.now().minusDays(days);
        List<Map<String, Object>> rows = alarmRecordMapper.selectList(
                        Wrappers.<AlarmRecordEntity>lambdaQuery()
                                .ge(AlarmRecordEntity::getTriggerTime, since)
                                .orderByDesc(AlarmRecordEntity::getTriggerTime))
                .stream()
                .filter(item -> deviceCode == null || containsIgnoreCase(item.getDeviceCode(), deviceCode))
                .filter(item -> status == null || status.equalsIgnoreCase(item.getStatus()))
                .limit(30)
                .map(item -> mapOf("level", item.getLevel(), "status", item.getStatus(),
                        "deviceCode", item.getDeviceCode(), "metric", item.getMetric(),
                        "triggerValue", item.getTriggerValue(), "message", item.getMessage(),
                        "triggerTime", item.getTriggerTime()))
                .collect(Collectors.toList());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("days", days);
        data.put("count", rows.size());
        data.put("rows", rows);
        return Map.of("source", "设备报警", "data", data);
    }

    private Map<String, Object> queryHomeSum(Map<String, Object> args) {
        LocalDateTime today = LocalDate.now().atStartOfDay();
        long receiptToday = receiptMapper.selectCount(Wrappers.<ReceiptEntity>lambdaQuery()
                .ge(ReceiptEntity::getCreateTime, today));
        long outboundToday = outboundMapper.selectCount(Wrappers.<OutboundEntity>lambdaQuery()
                .ge(OutboundEntity::getCreateTime, today));
        List<StockEntity> stocks = stockMapper.selectList(null);
        BigDecimal total = stocks.stream().map(item -> item.getTotal() == null ? BigDecimal.ZERO : item.getTotal())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal free = stocks.stream().map(item -> item.getFree() == null ? BigDecimal.ZERO : item.getFree())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, Object> task = queryTask(args).get("data") instanceof Map<?, ?> map
                ? (Map<String, Object>) map : Map.of();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("date", LocalDate.now().toString());
        data.put("receiptToday", receiptToday);
        data.put("outboundToday", outboundToday);
        data.put("stockTotal", total);
        data.put("stockFree", free);
        data.put("pendingTasks", task);
        return Map.of("source", "运营汇总", "data", data);
    }

    private Map<String, Object> recommendLocation(Map<String, Object> args) {
        Integer quantity = intArg(args, "quantity");
        List<Map<String, Object>> rows = locationMapper.selectList(Wrappers.<LocationEntity>lambdaQuery()
                        .eq(LocationEntity::getStatus, 1)
                        .orderByAsc(LocationEntity::getId)
                        .last("LIMIT 10")).stream()
                .map(item -> mapOf("locationId", item.getId(), "locationCode", item.getCode(),
                        "areaId", item.getAreaId(), "maxNum", item.getMaxNum(),
                        "maxVolume", item.getMaxVolume(), "maxWeight", item.getMaxWeight()))
                .collect(Collectors.toList());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("quantity", quantity);
        data.put("rows", rows);
        data.put("recommendRule", "优先同货品已占用库位合并、空闲且承重/容积满足；冷链货品只能进冷藏库区；最终以上架确认为准");
        data.put("note", rows.isEmpty() ? "当前没有空闲库位" : "建议人工确认承重与容积后再上架");
        return Map.of("source", "储位建议", "data", data);
    }

    private String arg(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() || "null".equalsIgnoreCase(text) ? null : text;
    }

    private Integer intArg(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(String.valueOf(value)).intValue();
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Object> buildToolData(String question) {
        String q = question == null ? "" : question;
        List<String> sources = new ArrayList<>();
        Map<String, Object> data = new LinkedHashMap<>();
        boolean stockIntent = q.contains("库存") || q.contains("多少") || q.contains("批次") || q.contains("临期");
        boolean anomalyIntent = q.contains("异常") || q.contains("差异") || q.contains("缺货");
        boolean locationIntent = q.contains("补货") || q.contains("储位") || q.contains("库位建议");
        boolean reportIntent = q.contains("日报") || q.contains("今日") || q.contains("汇总");
        boolean taskIntent = q.contains("任务") || q.contains("待办") || q.contains("该去哪");

        List<StockEntity> stocks = stockMapper.selectList(null);
        String keyword = extractKeyword(q);
        List<Map<String, Object>> stockRows = stocks.stream()
                .filter(s -> keyword == null || containsIgnoreCase(s.getGoodsName(), keyword)
                        || containsIgnoreCase(s.getGoodsCode(), keyword) || containsIgnoreCase(s.getOwnerName(), keyword))
                .limit(50)
                .map(this::stockMap)
                .collect(Collectors.toList());

        if (stockIntent || (!anomalyIntent && !locationIntent && !reportIntent && !taskIntent)) {
            data.put("stock", stockRows);
            data.put("stockCount", stockRows.size());
            sources.add("库存查询");
            if (stockRows.isEmpty()) {
                data.put("stockNote", "按当前关键词未查到库存");
            }
        }
        if (anomalyIntent) {
            List<Map<String, Object>> anomalies = new ArrayList<>();
            LocalDateTime today = LocalDate.now().atStartOfDay();
            outboundMapper.selectList(Wrappers.<OutboundEntity>lambdaQuery()
                    .ge(OutboundEntity::getCreateTime, today)).forEach(item -> {
                if (item.getStatus() != null && item.getStatus() != 6 && item.getStatus() != 3) {
                    anomalies.add(mapOf("type", "出库单未完成", "code", item.getCode(), "status", item.getStatus(),
                            "note", "创建于 " + item.getCreateTime()));
                }
            });
            receiptMapper.selectList(Wrappers.<ReceiptEntity>lambdaQuery()
                    .ge(ReceiptEntity::getCreateTime, today)).forEach(item -> {
                if (item.getStatus() != null && item.getStatus() != 6 && item.getStatus() != 3) {
                    anomalies.add(mapOf("type", "入库单未完成", "code", item.getCode(), "status", item.getStatus(),
                            "note", "创建于 " + item.getCreateTime()));
                }
            });
            data.put("anomalies", anomalies);
            sources.add("单据异常");
        }
        if (locationIntent) {
            List<LocationEntity> free = locationMapper.selectList(Wrappers.<LocationEntity>lambdaQuery()
                    .eq(LocationEntity::getStatus, 1));
            List<Map<String, Object>> locations = free.stream().limit(20).map(item -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("locationCode", item.getCode());
                row.put("areaId", item.getAreaId());
                row.put("maxVolume", item.getMaxVolume());
                row.put("maxWeight", item.getMaxWeight());
                return row;
            }).collect(Collectors.toList());
            data.put("freeLocations", locations);
            data.put("recommendRule", "优先同库区、空闲、承重/容积满足；冷链货品只能进冷藏库区");
            sources.add("储位建议");
        }
        if (reportIntent) {
            LocalDateTime today = LocalDate.now().atStartOfDay();
            long receivingToday = receivingMapper.selectCount(Wrappers.<ReceivingEntity>lambdaQuery()
                    .ge(ReceivingEntity::getCreateTime, today));
            long groundingToday = groundingMapper.selectCount(Wrappers.<GroundingEntity>lambdaQuery()
                    .ge(GroundingEntity::getCreateTime, today));
            long pickingToday = pickingMapper.selectCount(Wrappers.<PickingEntity>lambdaQuery()
                    .ge(PickingEntity::getCreateTime, today));
            long handoverToday = handoverMapper.selectCount(Wrappers.<HandoverEntity>lambdaQuery()
                    .ge(HandoverEntity::getCreateTime, today));
            long checkToday = checkTaskMapper.selectCount(Wrappers.<CheckTaskEntity>lambdaQuery()
                    .ge(CheckTaskEntity::getCreateTime, today));
            BigDecimal total = stocks.stream().map(s -> s.getTotal() == null ? BigDecimal.ZERO : s.getTotal())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            data.put("daily", mapOf("receivingTasks", receivingToday, "groundingTasks", groundingToday,
                    "pickingTasks", pickingToday, "handoverTasks", handoverToday, "checkTasks", checkToday,
                    "stockTotal", total));
            sources.add("运营日报");
        }
        if (taskIntent) {
            long receiving = receivingMapper.selectCount(Wrappers.<ReceivingEntity>lambdaQuery()
                    .in(ReceivingEntity::getStatus, 0, 1));
            long grounding = groundingMapper.selectCount(Wrappers.<GroundingEntity>lambdaQuery()
                    .in(GroundingEntity::getStatus, 0, 1));
            long picking = pickingMapper.selectCount(Wrappers.<PickingEntity>lambdaQuery()
                    .in(PickingEntity::getStatus, 0, 1));
            long handover = handoverMapper.selectCount(Wrappers.<HandoverEntity>lambdaQuery()
                    .in(HandoverEntity::getStatus, 0, 1));
            data.put("tasks", mapOf("receiving", receiving, "grounding", grounding, "picking", picking, "handover", handover));
            sources.add("待办任务");
        }
        if (q.contains("报警") || q.contains("设备")) {
            List<AlarmRecordEntity> active = alarmRecordMapper.selectList(
                    Wrappers.<AlarmRecordEntity>lambdaQuery()
                            .in(AlarmRecordEntity::getStatus, "TRIGGERED", "ACKED")
                            .orderByDesc(AlarmRecordEntity::getTriggerTime));
            data.put("alarms", active.stream().limit(20).map(item -> mapOf(
                    "level", item.getLevel(), "deviceCode", item.getDeviceCode(),
                    "message", item.getMessage(), "triggerTime", item.getTriggerTime())).collect(Collectors.toList()));
            sources.add("设备报警");
        }
        if (sources.isEmpty()) {
            sources.add("库存查询");
            data.put("stock", stockRows);
        }
        data.put("queryTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sources", sources);
        result.put("data", data);
        return result;
    }

    private Map<String, Object> stockMap(StockEntity stock) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("warehouse", stock.getWarehouseName());
        row.put("location", stock.getLocationCode());
        row.put("owner", stock.getOwnerName());
        row.put("goods", stock.getGoodsName());
        row.put("goodsCode", stock.getGoodsCode());
        row.put("batchNo", stock.getBatchNo());
        row.put("total", stock.getTotal());
        row.put("frozen", stock.getFrozen());
        row.put("free", stock.getFree());
        return row;
    }

    private String extractKeyword(String question) {
        String cleaned = question.replaceAll("还有多少|有多少|库存|查询|查一下|哪些|多少|的|吗|？|?", "");
        cleaned = cleaned.replaceAll("[\\s,，。]", "");
        if (cleaned.length() < 2 || cleaned.length() > 20) {
            return null;
        }
        return cleaned;
    }

    private boolean containsIgnoreCase(String source, String target) {
        return source != null && target != null && source.toLowerCase().contains(target.toLowerCase());
    }

    private Map<String, Object> mapOf(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }

    private String safeScene(String scene) {
        return scene == null || scene.isBlank() ? "chat" : scene.substring(0, Math.min(20, scene.length()));
    }

    private String trimRight(String value) {
        return value == null ? "" : value.replaceAll("/+$", "");
    }

    private void recordFailure(long tenantId) {
        try {
            String key = "ai:fail:" + tenantId;
            long count = redisTemplate.opsForValue().increment(key);
            redisTemplate.expire(key, Duration.ofMinutes(5));
            if (count >= 3) {
                redisTemplate.opsForValue().set("ai:breaker:" + tenantId, "1", Duration.ofMinutes(5));
            }
        } catch (Exception ignored) {
        }
    }

    private void logCall(long tenantId, long userId, String scene, String question,
                         Map<String, Object> result, String status, int costMs, String traceId) {
        try {
            AiCallLogEntity log = new AiCallLogEntity();
            log.setUserId(userId);
            log.setScene(safeScene(scene));
            log.setQuestion(question == null ? "" : question.substring(0, Math.min(2000, question.length())));
            log.setToolCalls(JSONUtil.toJsonStr(result.get("toolCalls")));
            Object answer = result.get("answer");
            log.setAnswerSummary(answer == null ? String.valueOf(result.get("error"))
                    : answer.toString().substring(0, Math.min(900, answer.toString().length())));
            log.setPromptTokens(result.get("promptTokens") instanceof Number n ? n.intValue() : 0);
            log.setCompletionTokens(result.get("completionTokens") instanceof Number n ? n.intValue() : 0);
            log.setCostMs(costMs);
            log.setStatus(status);
            log.setTraceId(traceId);
            aiCallLogMapper.insert(log);
        } catch (Exception e) {
            log.warn("AI 审计写入失败: {}", e.getMessage());
        }
        saveSceneLog(tenantId, userId, scene, question, result, traceId);
    }

    /**
     * 问答明细留痕：ai_scene_log 保存问题、答案、来源，feedback 供前端点“有用/没用”。
     */
    private void saveSceneLog(long tenantId, long userId, String scene, String question,
                              Map<String, Object> result, String traceId) {
        try {
            Object answer = result.get("answer");
            String answerText = answer == null ? String.valueOf(result.get("error")) : String.valueOf(answer);
            jdbcTemplate.update(
                    "INSERT INTO ai_scene_log (id, tenant_id, user_id, scene, question, answer, sources, trace_id, create_time) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())",
                    IdWorker.getId(), tenantId, userId, safeScene(scene),
                    question == null ? "" : question.substring(0, Math.min(1000, question.length())),
                    answerText == null ? "" : answerText.substring(0, Math.min(4000, answerText.length())),
                    JSONUtil.toJsonStr(result.getOrDefault("sources", List.of())),
                    traceId);
        } catch (Exception e) {
            log.warn("AI 场景日志写入失败: {}", e.getMessage());
        }
    }
}

