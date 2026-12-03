package com.itxinfei.xfwms.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.itxinfei.xfwms.ai.AiService;
import com.itxinfei.xfwms.common.base.BaseController;
import com.itxinfei.xfwms.common.base.R;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.dao.AiCallLogMapper;
import com.itxinfei.xfwms.entity.AiCallLogEntity;
import com.itxinfei.xfwms.entity.SysTenantEntity;
import com.itxinfei.xfwms.dao.SysTenantMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/ai")
@Tag(name = "AI 智能助手")
public class AiController extends BaseController {

    private final AiService aiService;
    private final AiCallLogMapper aiCallLogMapper;
    private final SysTenantMapper tenantMapper;
    private final StringRedisTemplate redisTemplate;

    public AiController(AiService aiService,
                        AiCallLogMapper aiCallLogMapper,
                        SysTenantMapper tenantMapper,
                        StringRedisTemplate redisTemplate) {
        this.aiService = aiService;
        this.aiCallLogMapper = aiCallLogMapper;
        this.tenantMapper = tenantMapper;
        this.redisTemplate = redisTemplate;
    }

    @Operation(summary = "AI 开关状态")
    @GetMapping("/status")
    public R<Map<String, Object>> status() {
        return success(aiService.status());
    }

    @Operation(summary = "AI 问答")
    @PostMapping("/chat")
    public R<Map<String, Object>> chat(@RequestBody Map<String, Object> data) {
        String question = data.get("question") == null ? null : String.valueOf(data.get("question"));
        String scene = data.get("scene") == null ? "chat" : String.valueOf(data.get("scene"));
        String conversationId = data.get("conversationId") == null ? null : String.valueOf(data.get("conversationId"));
        return success(aiService.chat(scene, question, conversationId));
    }

    @Operation(summary = "AI 调用审计分页")
    @GetMapping("/log/page")
    public R<Page<AiCallLogEntity>> logPage(@RequestParam Map<String, Object> data) {
        Page<AiCallLogEntity> page = getPage();
        IPage<AiCallLogEntity> result = aiCallLogMapper.selectPage(page,
                Wrappers.<AiCallLogEntity>lambdaQuery()
                        .eq(data.get("scene") != null, AiCallLogEntity::getScene, data.get("scene"))
                        .eq(data.get("status") != null, AiCallLogEntity::getStatus, data.get("status"))
                        .orderByDesc(AiCallLogEntity::getCreateTime));
        page.setRecords(result.getRecords());
        page.setTotal(result.getTotal());
        return success(page);
    }

    @Operation(summary = "AI 配额使用情况")
    @GetMapping("/quota")
    public R<Map<String, Object>> quota() {
        long tenantId = TenantContext.require();
        long userId = StpUtil.getLoginIdAsLong();
        SysTenantEntity tenant = tenantMapper.selectById(tenantId);
        String day = LocalDate.now().toString();
        String tenantKey = "ai:quota:tenant:" + tenantId + ":" + day;
        String userKey = "ai:quota:user:" + tenantId + ":" + userId + ":" + day;
        String tenantUsed = redisTemplate.opsForValue().get(tenantKey);
        String userUsed = redisTemplate.opsForValue().get(userKey);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tenantQuota", tenant == null ? 500 : tenant.getAiDailyQuota());
        result.put("tenantUsed", tenantUsed == null ? 0 : Integer.parseInt(tenantUsed));
        result.put("userQuota", tenant == null ? 50 : tenant.getAiUserDailyQuota());
        result.put("userUsed", userUsed == null ? 0 : Integer.parseInt(userUsed));
        return success(result);
    }

    @Operation(summary = "AI 审计导出 CSV")
    @GetMapping("/log/export")
    public void export(HttpServletResponse response) throws Exception {
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=ai_call_log.csv");
        PrintWriter writer = response.getWriter();
        writer.println("时间,场景,状态,问题,回答摘要,耗时ms,traceId");
        aiCallLogMapper.selectList(Wrappers.<AiCallLogEntity>lambdaQuery()
                .orderByDesc(AiCallLogEntity::getCreateTime).last("limit 1000"))
                .forEach(item -> writer.println(String.join(",",
                        csv(item.getCreateTime() == null ? "" : item.getCreateTime().toString()),
                        csv(item.getScene()), csv(item.getStatus()), csv(item.getQuestion()),
                        csv(item.getAnswerSummary()), String.valueOf(item.getCostMs()), csv(item.getTraceId()))));
        writer.flush();
    }

    private String csv(String value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
