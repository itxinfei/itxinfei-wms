package com.itxinfei.xfwms.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.sql.Date;

/** 批次主数据。收货完成时按实收明细建批次，库存仍按 batch_no 关联。 */
@Slf4j
@Service
public class BatchService {

    private final JdbcTemplate jdbcTemplate;

    public BatchService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void ensure(Long goodsId, String goodsCode, String goodsName, String batchNo,
                       LocalDate produceDate, LocalDate expireDate) {
        if (goodsId == null || batchNo == null || batchNo.isBlank()) {
            return;
        }
        long tenantId = TenantContext.require();
        jdbcTemplate.update("INSERT INTO wms_batch (id,tenant_id,batch_no,goods_id,goods_code,goods_name,produce_date,expire_date,status,logic_del,version,create_time) "
                        + "VALUES (?,?,?,?,?,?,?,?,1,1,0,NOW()) "
                        + "ON DUPLICATE KEY UPDATE produce_date=COALESCE(VALUES(produce_date),produce_date), "
                        + "expire_date=COALESCE(VALUES(expire_date),expire_date), goods_code=VALUES(goods_code), "
                        + "goods_name=VALUES(goods_name), status=1, logic_del=1, update_time=NOW()",
                IdWorker.getId(), tenantId, batchNo.trim(), goodsId, goodsCode, goodsName,
                produceDate == null ? null : Date.valueOf(produceDate),
                expireDate == null ? null : Date.valueOf(expireDate));
    }
}

