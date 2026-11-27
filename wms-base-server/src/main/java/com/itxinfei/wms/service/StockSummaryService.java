package com.itxinfei.wms.service;

import com.itxinfei.wms.common.tenant.TenantContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 全仓库存健康汇总。只读，不参与库存调整。
 */
@Service
public class StockSummaryService {

    private final JdbcTemplate jdbcTemplate;

    public StockSummaryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> summary() {
        Long tenantId = TenantContext.require();
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT COUNT(DISTINCT CONCAT(goods_id, '|', COALESCE(batch_no, ''))) AS batchCount, " +
                        "COALESCE(SUM(total), 0) AS totalQty, " +
                        "COALESCE(SUM(frozen), 0) AS frozenQty, " +
                        "COALESCE(SUM(manual_frozen), 0) AS manualFrozenQty, " +
                        "COALESCE(SUM(free), 0) AS freeQty, " +
                        "COUNT(DISTINCT CASE WHEN location_id > 0 THEN location_id END) AS locationCount, " +
                        "COUNT(DISTINCT CASE WHEN free <= 0 THEN CONCAT(goods_id, '|', COALESCE(batch_no, '')) END) AS zeroFreeBatches, " +
                        "COALESCE(SUM(CASE WHEN create_time >= DATE_SUB(NOW(), INTERVAL 30 DAY) " +
                        "THEN total ELSE 0 END), 0) AS age0To30Qty, " +
                        "COALESCE(SUM(CASE WHEN create_time < DATE_SUB(NOW(), INTERVAL 30 DAY) " +
                        "AND create_time >= DATE_SUB(NOW(), INTERVAL 60 DAY) THEN total ELSE 0 END), 0) AS age31To60Qty, " +
                        "COALESCE(SUM(CASE WHEN create_time < DATE_SUB(NOW(), INTERVAL 60 DAY) " +
                        "AND create_time >= DATE_SUB(NOW(), INTERVAL 90 DAY) THEN total ELSE 0 END), 0) AS age61To90Qty, " +
                        "COALESCE(SUM(CASE WHEN create_time < DATE_SUB(NOW(), INTERVAL 90 DAY) " +
                        "THEN total ELSE 0 END), 0) AS ageOver90Qty " +
                        "FROM wms_stock WHERE tenant_id = ? AND total > 0 AND logic_del = 1",
                tenantId);
        return toResult(row);
    }

    private Map<String, Object> toResult(Map<String, Object> row) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("batchCount", longValue(row.get("batchCount")));
        result.put("totalQty", decimalValue(row.get("totalQty")));
        result.put("frozenQty", decimalValue(row.get("frozenQty")));
        result.put("manualFrozenQty", decimalValue(row.get("manualFrozenQty")));
        result.put("freeQty", decimalValue(row.get("freeQty")));
        result.put("locationCount", longValue(row.get("locationCount")));
        result.put("zeroFreeBatches", longValue(row.get("zeroFreeBatches")));
        result.put("age0To30Qty", decimalValue(row.get("age0To30Qty")));
        result.put("age31To60Qty", decimalValue(row.get("age31To60Qty")));
        result.put("age61To90Qty", decimalValue(row.get("age61To90Qty")));
        result.put("ageOver90Qty", decimalValue(row.get("ageOver90Qty")));
        return result;
    }

    private long longValue(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private BigDecimal decimalValue(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        return value instanceof Number number ? BigDecimal.valueOf(number.doubleValue()) : BigDecimal.ZERO;
    }
}
