package com.itxinfei.xfwms.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.entity.IncreaseDecreaseEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** 损益明细镜像，主表一库存一行，明细表保留货品/库位/批次维度。 */
@Slf4j
@Service
public class IncreaseDecreaseMirrorService {

    private final JdbcTemplate jdbcTemplate;

    public IncreaseDecreaseMirrorService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void mirror(IncreaseDecreaseEntity loss) {
        if (loss == null || loss.getStockId() == null) {
            return;
        }
        long tenantId = TenantContext.require();
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT goods_id,goods_code,goods_name,warehouse_id,location_id,batch_no FROM wms_stock WHERE tenant_id=? AND id=?",
                tenantId, loss.getStockId());
        if (rows.isEmpty()) {
            return;
        }
        Map<String, Object> stock = rows.get(0);
        BigDecimal raw = loss.getIdNum() == null ? BigDecimal.ZERO : loss.getIdNum();
        BigDecimal qty = raw.abs();
        String changeType = raw.signum() >= 0 ? "INCREASE" : "DECREASE";
        jdbcTemplate.update("INSERT INTO wms_increase_decrease_list "
                        + "(id,tenant_id,master_id,goods_id,goods_code,goods_name,warehouse_id,location_id,batch_no,"
                        + "change_type,qty,logic_del,version,create_time) VALUES (?,?,?,?,?,?,?,?,?,?,?,1,0,NOW())",
                IdWorker.getId(), tenantId, loss.getId(), stock.get("goods_id"), stock.get("goods_code"),
                stock.get("goods_name"), stock.get("warehouse_id"), stock.get("location_id"), stock.get("batch_no"),
                changeType, qty);
    }
}
