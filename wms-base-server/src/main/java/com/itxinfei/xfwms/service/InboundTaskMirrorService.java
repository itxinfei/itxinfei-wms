package com.itxinfei.xfwms.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import com.itxinfei.xfwms.entity.GroundingEntity;
import com.itxinfei.xfwms.entity.LocationEntity;
import com.itxinfei.xfwms.entity.ReceiptEntity;
import com.itxinfei.xfwms.entity.ReceiptListEntity;
import com.itxinfei.xfwms.entity.ReceivingEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/** 入库作业明细/任务日志镜像，保留任务级审计，不影响主表状态机。 */
@Slf4j
@Service
public class InboundTaskMirrorService {

    private final JdbcTemplate jdbcTemplate;

    public InboundTaskMirrorService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void receivingList(ReceivingEntity task, ReceiptEntity receipt, ReceiptListEntity detail) {
        long tenantId = TenantContext.require();
        jdbcTemplate.update("INSERT INTO wms_receiving_list "
                        + "(id,tenant_id,receiving_id,receipt_id,receipt_list_id,goods_id,goods_code,goods_name,batch_no,"
                        + "plan_num,received_num,damage_num,produce_date,expire_date,logic_del,version,create_time) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,0,NOW())",
                IdWorker.getId(), tenantId, task.getId(), receipt.getId(), detail.getId(),
                detail.getGoodsId(), detail.getGoodsCode(), detail.getGoodsName(), detail.getBatchNo(),
                detail.getPlanNum() == null ? 0 : detail.getPlanNum(),
                detail.getReceivedNum() == null ? 0 : detail.getReceivedNum(),
                detail.getDamagedNum() == null ? 0 : detail.getDamagedNum(),
                detail.getProduceDate() == null ? null : Date.valueOf(detail.getProduceDate()),
                detail.getExpireDate() == null ? null : Date.valueOf(detail.getExpireDate()));
    }

    public void groundingList(Long groundingId, ReceiptEntity receipt, ReceiptListEntity detail,
                              Long warehouseId, Long areaId, Long locationId, String locationCode,
                              Integer putNum, Integer status) {
        long tenantId = TenantContext.require();
        jdbcTemplate.update("INSERT INTO wms_grounding_list "
                        + "(id,tenant_id,grounding_id,receipt_id,goods_id,goods_code,goods_name,warehouse_id,area_id,"
                        + "location_id,location_code,batch_no,plan_num,put_num,status,logic_del,version,create_time) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,0,NOW())",
                IdWorker.getId(), tenantId, groundingId, receipt.getId(), detail.getGoodsId(),
                detail.getGoodsCode(), detail.getGoodsName(), warehouseId, areaId, locationId, locationCode,
                detail.getBatchNo(), detail.getReceivedNum() == null ? 0 : detail.getReceivedNum(),
                putNum == null ? 0 : putNum, status == null ? 0 : status);
    }

    public void groundingList(GroundingEntity task, ReceiptEntity receipt, LocationEntity location,
                              int putNum, int status) {
        if (task == null || receipt == null || location == null) {
            return;
        }
        long tenantId = TenantContext.require();
        jdbcTemplate.update("INSERT INTO wms_grounding_list "
                        + "(id,tenant_id,grounding_id,receipt_id,goods_id,goods_code,goods_name,warehouse_id,area_id,"
                        + "location_id,location_code,batch_no,plan_num,put_num,status,logic_del,version,create_time) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1,0,NOW())",
                IdWorker.getId(), tenantId, task.getId(), receipt.getId(), task.getGoodsId(),
                task.getGoodsCode(), task.getGoodsName(), receipt.getWarehouseId(), location.getAreaId(),
                location.getId(), location.getCode(), task.getBatchNo(),
                task.getPlanNum() == null ? 0 : task.getPlanNum(), putNum, status);
    }

    public void log(Long receiptId, Long taskId, String taskType, String action, Integer status,
                    Long operatorId, String operatorName, String remark) {
        long tenantId = TenantContext.require();
        jdbcTemplate.update("INSERT INTO wms_inbound_task_log "
                        + "(id,tenant_id,receipt_id,task_id,task_type,action,status,operator_id,operator_name,remark,create_time) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                IdWorker.getId(), tenantId, receiptId, taskId, taskType, action, status, operatorId,
                operatorName, remark, Timestamp.valueOf(LocalDateTime.now()));
    }
}

