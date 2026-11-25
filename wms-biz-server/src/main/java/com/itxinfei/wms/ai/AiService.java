package com.itxinfei.wms.ai;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.itxinfei.wms.common.base.BizException;
import com.itxinfei.wms.common.base.ErrorCode;
import com.itxinfei.wms.common.tenant.TenantContext;
import com.itxinfei.wms.config.AiProperties;
import com.itxinfei.wms.dao.*;
import com.itxinfei.wms.entity.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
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
                     StringRedisTemplate redisTemplate) {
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
                Map<String, Object> toolData = buildToolData(question);
                List<Map<String, String>> history = loadHistory(tenantId, userId, convId);
                Map<String, Object> result = callModel(safeSceneName, question, convId, toolData, history, traceId);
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
            logCall(tenantId, userId, safeSceneName, question, Map.of("error", e.getMessage()), "FAILED",
                    (int) (System.currentTimeMillis() - start), traceId);
            throw e;
        } catch (Exception e) {
            recordFailure(tenantId);
            logCall(tenantId, userId, safeSceneName, question, Map.of("error", e.getMessage()), "FAILED",
                    (int) (System.currentTimeMillis() - start), traceId);
            throw new BizException(ErrorCode.AI_UPSTREAM_ERROR, "AI 服务调用失败：" + e.getMessage());
        }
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
                                          Map<String, Object> toolData,
                                          List<Map<String, String>> history,
                                          String traceId) throws Exception {
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()
                || properties.getModel() == null || properties.getModel().isBlank()) {
            throw new BizException(ErrorCode.AI_UPSTREAM_ERROR, "未配置 ai.api-key / ai.model");
        }
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));
        if (history != null) {
            messages.addAll(history);
        }
        messages.add(Map.of("role", "user", "content",
                "问题：" + question + "\n场景：" + safeScene(scene)
                        + "\n工具数据（JSON，数字以此为准）：\n" + JSONUtil.toJsonStr(toolData)));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", properties.getModel());
        body.put("messages", messages);
        body.put("temperature", properties.getTemperature());
        body.put("stream", false);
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
        JSONObject json = JSONUtil.parseObj(response.body());
        JSONArray choices = json.getJSONArray("choices");
        if (choices == null || choices.isEmpty()) {
            throw new BizException(ErrorCode.AI_UPSTREAM_ERROR, "模型没有返回内容");
        }
        JSONObject message = choices.getJSONObject(0).getJSONObject("message");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("answer", message == null ? "" : message.getStr("content"));
        result.put("sources", toolData.get("sources"));
        result.put("toolData", toolData.get("data"));
        result.put("traceId", traceId);
        JSONObject usage = json.getJSONObject("usage");
        result.put("promptTokens", usage == null ? 0 : usage.getInt("prompt_tokens", 0));
        result.put("completionTokens", usage == null ? 0 : usage.getInt("completion_tokens", 0));
        return result;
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
            log.setToolCalls(JSONUtil.toJsonStr(result.get("toolData")));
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
    }
}

