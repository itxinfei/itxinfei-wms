package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.tenant.TenantContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 入库/出库列表的阶段数量摘要。只做计数，不改单据状态。
 */
@Service
public class DocumentStageService {

    private final JdbcTemplate jdbcTemplate;

    public DocumentStageService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Map<String, Long> receiptStatus(Long warehouseId, Long ownerId, String code, String type) {
        StringBuilder sql = new StringBuilder("SELECT status, COUNT(*) AS cnt FROM wms_receipt " +
                "WHERE tenant_id = ? AND logic_del = 1");
        List<Object> args = new ArrayList<>();
        args.add(TenantContext.require());
        appendLong(sql, args, " AND warehouse_id = ?", warehouseId);
        appendLong(sql, args, " AND owner_id = ?", ownerId);
        appendLike(sql, args, " AND code LIKE ?", code);
        if (StringUtils.hasText(type)) {
            sql.append(" AND type = ?");
            args.add(type.trim());
        }
        sql.append(" GROUP BY status ORDER BY status");
        return counts(sql.toString(), args);
    }

    public Map<String, Long> outboundStatus(String code, String ownerName) {
        StringBuilder sql = new StringBuilder("SELECT status, COUNT(*) AS cnt FROM wms_outbound " +
                "WHERE tenant_id = ? AND logic_del = 1");
        List<Object> args = new ArrayList<>();
        args.add(TenantContext.require());
        appendLike(sql, args, " AND code LIKE ?", code);
        appendLike(sql, args, " AND owner_name LIKE ?", ownerName);
        sql.append(" GROUP BY status ORDER BY status");
        return counts(sql.toString(), args);
    }

    private void appendLong(StringBuilder sql, List<Object> args, String clause, Long value) {
        if (value != null) {
            sql.append(clause);
            args.add(value);
        }
    }

    private void appendLike(StringBuilder sql, List<Object> args, String clause, String value) {
        if (StringUtils.hasText(value)) {
            sql.append(clause);
            args.add("%" + value.trim() + "%");
        }
    }

    private Map<String, Long> counts(String sql, List<Object> args) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (Map<String, Object> row : jdbcTemplate.queryForList(sql, args.toArray())) {
            Object status = row.get("status");
            Object count = row.get("cnt");
            if (status instanceof Number statusNumber && count instanceof Number countNumber) {
                result.put(String.valueOf(statusNumber.intValue()), countNumber.longValue());
            }
        }
        return result;
    }
}
