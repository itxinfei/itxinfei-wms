package com.itxinfei.xfwms.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.itxinfei.xfwms.common.base.BizException;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.entity.StockEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 盘点库位锁：盘点清单生成时锁库位，盘点完成/取消/删除时释放。
 * 独立锁表，不占用 wms_location.status，避免“占用”和“锁定”互相覆盖。
 */
@Service
public class LocationLockService {

    private final JdbcTemplate jdbcTemplate;

    public LocationLockService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(rollbackFor = Exception.class)
    public int lockForCheck(Long checkId, String checkCode, List<StockEntity> stocks) {
        Long tenantId = TenantContext.require();
        Map<Long, String> locations = new LinkedHashMap<>();
        for (StockEntity stock : stocks) {
            if (stock.getLocationId() != null) {
                locations.putIfAbsent(stock.getLocationId(), stock.getLocationCode());
            }
        }
        if (locations.isEmpty()) {
            return 0;
        }
        List<Object> args = new ArrayList<>();
        args.add(tenantId);
        args.add(checkId);
        StringBuilder placeholders = new StringBuilder();
        for (Long locationId : locations.keySet()) {
            if (placeholders.length() > 0) {
                placeholders.append(',');
            }
            placeholders.append('?');
            args.add(locationId);
        }
        List<Map<String, Object>> conflicts = jdbcTemplate.queryForList(
                "select location_id, location_code, check_code from wms_location_lock " +
                        "where tenant_id = ? and check_id <> ? and logic_del = 1 and status = 1 " +
                        "and location_id in (" + placeholders + ")",
                args.toArray());
        if (!conflicts.isEmpty()) {
            Map<String, Object> first = conflicts.get(0);
            throw new BizException("库位 " + first.get("location_code") + " 正在盘点（"
                    + first.get("check_code") + "），不能重复锁定");
        }
        List<Object[]> rows = new ArrayList<>();
        for (Map.Entry<Long, String> entry : locations.entrySet()) {
            rows.add(new Object[]{IdWorker.getId(), tenantId, entry.getKey(), entry.getValue(),
                    checkId, checkCode});
        }
        jdbcTemplate.batchUpdate(
                "insert into wms_location_lock (id, tenant_id, location_id, location_code, check_id, check_code, status, logic_del, version) " +
                        "values (?, ?, ?, ?, ?, ?, 1, 1, 0) on duplicate key update status = 1, logic_del = 1, release_time = null",
                rows);
        return locations.size();
    }

    public void releaseForCheck(Long checkId) {
        jdbcTemplate.update("update wms_location_lock set status = 0, release_time = now(), logic_del = 1 " +
                        "where tenant_id = ? and check_id = ? and status = 1",
                TenantContext.require(), checkId);
    }

    public boolean isLocationLocked(Long locationId) {
        if (locationId == null) {
            return false;
        }
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from wms_location_lock where tenant_id = ? and location_id = ? and status = 1 and logic_del = 1",
                Integer.class, TenantContext.require(), locationId);
        return count != null && count > 0;
    }

    public void assertLocationWritable(Long locationId, String action) {
        if (isLocationLocked(locationId)) {
            throw new BizException("库位正在盘点锁定，禁止" + action);
        }
    }

    /** 当前租户所有盘点锁定的库位 ID，用于库位视图显示状态色。 */
    public java.util.Set<Long> lockedLocationIds() {
        return new java.util.HashSet<>(jdbcTemplate.queryForList(
                "select location_id from wms_location_lock where tenant_id = ? and status = 1 and logic_del = 1",
                Long.class, TenantContext.require()));
    }

    public void assertStockWritable(Long stockId, String action) {
        if (stockId == null) {
            return;
        }
        List<Long> locations = jdbcTemplate.queryForList(
                "select location_id from wms_stock where id = ? and logic_del = 1",
                Long.class, stockId);
        if (!locations.isEmpty()) {
            assertLocationWritable(locations.get(0), action);
        }
    }
}
