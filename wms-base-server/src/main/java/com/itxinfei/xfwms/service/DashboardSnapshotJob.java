package com.itxinfei.xfwms.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 看板快照：每 5 分钟把待办、库存、今日出入库汇总落到 wms_dashboard_snapshot。
 * 只做汇总缓存与趋势留档，不替代 /home/* 的实时查询，避免前端读到过期数据。
 */
@Slf4j
@Component
public class DashboardSnapshotJob {

    private final JdbcTemplate jdbcTemplate;
    private final JsonMapper jsonMapper;

    public DashboardSnapshotJob(JdbcTemplate jdbcTemplate, JsonMapper jsonMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.jsonMapper = jsonMapper;
    }

    @Scheduled(initialDelay = 60_000L, fixedDelay = 300_000L)
    public void capture() {
        List<Long> tenants;
        try {
            tenants = jdbcTemplate.queryForList(
                    "SELECT id FROM sys_tenant WHERE status = 1 AND logic_del = 1", Long.class);
        } catch (Exception e) {
            log.warn("看板快照读取租户失败：{}", e.getMessage());
            return;
        }
        for (Long tenantId : tenants) {
            try {
                captureTenant(tenantId);
            } catch (Exception e) {
                log.warn("看板快照失败 tenant={}, {}", tenantId, e.getMessage());
            }
        }
    }

    public void captureTenant(Long tenantId) {
        LocalDate today = LocalDate.now();

        long receiving = count("SELECT COUNT(*) FROM wms_receiving WHERE tenant_id = ? AND status IN (0,1) AND logic_del = 1", tenantId);
        long grounding = count("SELECT COUNT(*) FROM wms_grounding WHERE tenant_id = ? AND status IN (0,1) AND logic_del = 1", tenantId);
        long picking = count("SELECT COUNT(*) FROM wms_picking WHERE tenant_id = ? AND status IN (0,1) AND logic_del = 1", tenantId);
        long handover = count("SELECT COUNT(*) FROM wms_handover WHERE tenant_id = ? AND status IN (0,1) AND logic_del = 1", tenantId);
        long increaseDecrease = count("SELECT COUNT(*) FROM wms_increase_decrease WHERE tenant_id = ? AND status = 1 AND logic_del = 1", tenantId);
        long offlineDevice = count("SELECT COUNT(*) FROM wms_device WHERE tenant_id = ? AND status = 0 AND last_heartbeat IS NOT NULL AND logic_del = 1", tenantId);
        long todoTotal = receiving + grounding + picking + handover + increaseDecrease + offlineDevice;
        Map<String, Object> todo = new LinkedHashMap<>();
        todo.put("receiving", receiving);
        todo.put("grounding", grounding);
        todo.put("picking", picking);
        todo.put("handover", handover);
        todo.put("increaseDecrease", increaseDecrease);
        todo.put("offlineDevice", offlineDevice);
        upsert(tenantId, today, "todo", "待办汇总", BigDecimal.valueOf(todoTotal), todo);

        long stockRows = count("SELECT COUNT(*) FROM wms_stock WHERE tenant_id = ? AND total > 0 AND logic_del = 1", tenantId);
        long stockLocations = count("SELECT COUNT(DISTINCT location_id) FROM wms_stock WHERE tenant_id = ? AND location_id > 0 AND logic_del = 1", tenantId);
        BigDecimal stockQty = sum("SELECT COALESCE(SUM(total),0) FROM wms_stock WHERE tenant_id = ? AND logic_del = 1", tenantId);
        Map<String, Object> stock = new LinkedHashMap<>();
        stock.put("rows", stockRows);
        stock.put("locations", stockLocations);
        stock.put("totalQty", stockQty);
        upsert(tenantId, today, "stock", "库存汇总", stockQty, stock);

        long inboundTasks = count("SELECT COUNT(*) FROM wms_receipt WHERE tenant_id = ? AND create_time >= ? AND logic_del = 1", tenantId, today.atStartOfDay());
        long outboundTasks = count("SELECT COUNT(*) FROM wms_outbound WHERE tenant_id = ? AND create_time >= ? AND logic_del = 1", tenantId, today.atStartOfDay());
        BigDecimal received = sum("SELECT COALESCE(SUM(received_num),0) FROM wms_receiving WHERE tenant_id = ? AND create_time >= ? AND logic_del = 1", tenantId, today.atStartOfDay());
        BigDecimal shipped = sum("SELECT COALESCE(SUM(goods_num),0) FROM wms_outbound WHERE tenant_id = ? AND status = 6 AND create_time >= ? AND logic_del = 1", tenantId, today.atStartOfDay());
        Map<String, Object> todayMetric = new LinkedHashMap<>();
        todayMetric.put("inbound", inboundTasks);
        todayMetric.put("outbound", outboundTasks);
        todayMetric.put("receivedNum", received);
        todayMetric.put("shippedNum", shipped);
        upsert(tenantId, today, "today", "今日出入库", BigDecimal.valueOf(inboundTasks + outboundTasks), todayMetric);
    }

    private long count(String sql, Object... args) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    private BigDecimal sum(String sql, Object... args) {
        BigDecimal value = jdbcTemplate.queryForObject(sql, BigDecimal.class, args);
        return value == null ? BigDecimal.ZERO : value;
    }

    private void upsert(Long tenantId, LocalDate date, String metric, String name,
                        BigDecimal value, Map<String, Object> payload) {
        String json;
        try {
            json = jsonMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new IllegalStateException("看板快照 JSON 序列化失败", e);
        }
        jdbcTemplate.update(
                "INSERT INTO wms_dashboard_snapshot "
                        + "(id,tenant_id,snapshot_date,metric,metric_name,value,payload,create_time,update_time) "
                        + "VALUES (?,?,?,?,?,?,?,NOW(),NOW()) "
                        + "ON DUPLICATE KEY UPDATE metric_name=VALUES(metric_name), "
                        + "value=VALUES(value), payload=VALUES(payload), update_time=NOW()",
                IdWorker.getId(), tenantId, date, metric, name, value, json);
    }
}
