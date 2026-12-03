package com.itxinfei.xfwms.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.entity.OutboundEntity;
import com.itxinfei.xfwms.entity.OutboundListEntity;
import com.itxinfei.xfwms.entity.PickingEntity;
import com.itxinfei.xfwms.entity.StockEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/** 出库拣货/交接明细镜像，主表状态机不依赖这些表。 */
@Slf4j
@Service
public class OutboundTaskMirrorService {

    private final JdbcTemplate jdbcTemplate;

    public OutboundTaskMirrorService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public record Allocation(Long outboundListId, Long stockId, Long locationId, String locationCode,
                             Long goodsId, String goodsCode, String goodsName, String batchNo,
                             BigDecimal allocQty) {
    }

    public void pickingList(PickingEntity task, OutboundEntity outbound, List<Allocation> allocations) {
        if (task == null || allocations == null) {
            return;
        }
        long tenantId = TenantContext.require();
        for (Allocation a : allocations) {
            jdbcTemplate.update("INSERT INTO wms_picking_list "
                            + "(id,tenant_id,picking_id,outbound_id,outbound_list_id,stock_id,warehouse_id,owner_id,"
                            + "location_id,location_code,goods_id,goods_code,goods_name,batch_no,alloc_qty,picked_qty,status,logic_del,version,create_time) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,0,0,1,0,NOW())",
                    IdWorker.getId(), tenantId, task.getId(), outbound.getId(), a.outboundListId(), a.stockId(),
                    outbound.getWarehouseId(), outbound.getOwnerId(), a.locationId(), a.locationCode(),
                    a.goodsId(), a.goodsCode(), a.goodsName(), a.batchNo(), a.allocQty());
        }
    }

    public void handoverList(Long handoverId, OutboundEntity outbound, OutboundListEntity item,
                             StockEntity stock, BigDecimal planNum, BigDecimal realNum) {
        long tenantId = TenantContext.require();
        BigDecimal plan = planNum == null ? BigDecimal.ZERO : planNum;
        BigDecimal real = realNum == null ? BigDecimal.ZERO : realNum;
        jdbcTemplate.update("INSERT INTO wms_handover_list "
                        + "(id,tenant_id,handover_id,outbound_id,outbound_list_id,goods_id,goods_code,goods_name,batch_no,"
                        + "plan_num,real_num,diff_num,logic_del,version,create_time) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,1,0,NOW())",
                IdWorker.getId(), tenantId, handoverId, outbound.getId(), item.getId(), item.getGoodsId(),
                item.getGoodsCode(), item.getGoodsName(), stock == null ? null : stock.getBatchNo(),
                plan, real, plan.subtract(real));
    }
}

