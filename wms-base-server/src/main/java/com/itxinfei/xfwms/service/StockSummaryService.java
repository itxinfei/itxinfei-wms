package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.tenant.TenantContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 库存健康汇总。只读，不参与库存调整。
 * 汇总口径可跟随仓库/货主筛选；不传时统计整个租户。
 */
@Service
public class StockSummaryService {

    /** 批次口径：仓库 + 货主 + 货品 + 批次，跨仓或跨货主同批次分开计数。 */
    private static final String BATCH_KEY =
            "CONCAT(warehouse_id, '|', COALESCE(owner_id, 0), '|', goods_id, '|', COALESCE(batch_no, ''))";

    private final JdbcTemplate jdbcTemplate;

    public StockSummaryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Object> summary(Long warehouseId, Long ownerId) {
        Long tenantId = TenantContext.require();
        StringBuilder where = new StringBuilder(" WHERE tenant_id = ? AND total > 0 AND logic_del = 1");
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        if (warehouseId != null) {
            where.append(" AND warehouse_id = ?");
            args.add(warehouseId);
        }
        if (ownerId != null) {
            where.append(" AND owner_id = ?");
            args.add(ownerId);
        }
        String sql = "SELECT COUNT(DISTINCT " + BATCH_KEY + ") AS batchCount, " +
                "COALESCE(SUM(total), 0) AS totalQty, " +
                "COALESCE(SUM(frozen), 0) AS frozenQty, " +
                "COALESCE(SUM(manual_frozen), 0) AS manualFrozenQty, " +
                "COALESCE(SUM(free), 0) AS freeQty, " +
                "COUNT(DISTINCT CASE WHEN location_id > 0 THEN location_id END) AS locationCount, " +
                "COUNT(DISTINCT CASE WHEN free <= 0 THEN " + BATCH_KEY + " END) AS zeroFreeBatches, " +
                "COUNT(DISTINCT CASE WHEN expire_date IS NOT NULL AND expire_date < CURRENT_DATE " +
                "THEN " + BATCH_KEY + " END) AS expiredBatches, " +
                "COUNT(DISTINCT CASE WHEN expire_date IS NOT NULL AND expire_date >= CURRENT_DATE " +
                "AND expire_date <= DATE_ADD(CURRENT_DATE, INTERVAL 30 DAY) " +
                "THEN " + BATCH_KEY + " END) AS expiringBatches, " +
                "COALESCE(SUM(CASE WHEN create_time >= DATE_SUB(NOW(), INTERVAL 30 DAY) " +
                "THEN total ELSE 0 END), 0) AS age0To30Qty, " +
                "COALESCE(SUM(CASE WHEN create_time < DATE_SUB(NOW(), INTERVAL 30 DAY) " +
                "AND create_time >= DATE_SUB(NOW(), INTERVAL 60 DAY) THEN total ELSE 0 END), 0) AS age31To60Qty, " +
                "COALESCE(SUM(CASE WHEN create_time < DATE_SUB(NOW(), INTERVAL 60 DAY) " +
                "AND create_time >= DATE_SUB(NOW(), INTERVAL 90 DAY) THEN total ELSE 0 END), 0) AS age61To90Qty, " +
                "COALESCE(SUM(CASE WHEN create_time < DATE_SUB(NOW(), INTERVAL 90 DAY) " +
                "THEN total ELSE 0 END), 0) AS ageOver90Qty " +
                "FROM wms_stock" + where;
        Map<String, Object> row = jdbcTemplate.queryForMap(sql, args.toArray());
        Map<String, Object> result = toResult(row);
        result.put("belowSafetyGoods", safety(warehouseId, ownerId).size());
        return result;
    }

    /**
     * 低于安全库存的货品：按当前筛选范围内可用量汇总，0 库存也参与。
     */
    public List<Map<String, Object>> safety(Long warehouseId, Long ownerId) {
        Long tenantId = TenantContext.require();
        StringBuilder stockWhere = new StringBuilder(" WHERE s.tenant_id = ? AND s.logic_del = 1 AND s.total > 0");
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        if (warehouseId != null) {
            stockWhere.append(" AND s.warehouse_id = ?");
            args.add(warehouseId);
        }
        if (ownerId != null) {
            stockWhere.append(" AND s.owner_id = ?");
            args.add(ownerId);
        }
        String sql = "SELECT g.id AS goods_id, g.code AS goods_code, g.name AS goods_name, g.unit AS unit, " +
                "g.safety_stock AS safety_stock, COALESCE(t.free_qty, 0) AS free_qty, " +
                "g.safety_stock - COALESCE(t.free_qty, 0) AS shortage_qty " +
                "FROM wms_goods g " +
                "LEFT JOIN (" +
                "  SELECT s.goods_id, SUM(s.free) AS free_qty FROM wms_stock s" + stockWhere +
                "  GROUP BY s.goods_id" +
                ") t ON t.goods_id = g.id " +
                "WHERE g.tenant_id = ? AND g.logic_del = 1 AND g.safety_stock > 0 " +
                "AND COALESCE(t.free_qty, 0) < g.safety_stock " +
                "ORDER BY shortage_qty DESC, g.code ASC";
        args.add(tenantId);
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("goodsId", rs.getLong("goods_id"));
            item.put("goodsCode", rs.getString("goods_code"));
            item.put("goodsName", rs.getString("goods_name"));
            item.put("unit", rs.getString("unit"));
            item.put("safetyStock", rs.getBigDecimal("safety_stock"));
            item.put("freeQty", rs.getBigDecimal("free_qty"));
            item.put("shortageQty", rs.getBigDecimal("shortage_qty"));
            return item;
        }, args.toArray());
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
        result.put("expiredBatches", longValue(row.get("expiredBatches")));
        result.put("expiringBatches", longValue(row.get("expiringBatches")));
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
