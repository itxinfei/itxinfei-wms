package com.itxinfei.xfwms.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** 盘点任务明细镜像：从 wms_check_list 一次性拷入任务表，任务重跑不会重复。 */
@Slf4j
@Service
public class CheckTaskMirrorService {

    private final JdbcTemplate jdbcTemplate;

    public CheckTaskMirrorService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void mirror(Long taskId) {
        long tenantId = TenantContext.require();
        jdbcTemplate.update("INSERT INTO wms_check_task_list "
                        + "(id,tenant_id,task_id,check_id,stock_id,warehouse_id,location_id,location_code,"
                        + "goods_id,goods_code,goods_name,batch_no,book_qty,actual_qty,diff_qty,logic_del,version,create_time) "
                        + "SELECT ?, ?, cl.task_id, cl.master_id, cl.stock_id, s.warehouse_id, s.location_id, cl.location_code, "
                        + "s.goods_id, cl.goods_code, cl.goods_name, cl.batch_no, cl.stock_num, cl.check_num, cl.difference_num, 1, 0, NOW() "
                        + "FROM wms_check_list cl LEFT JOIN wms_stock s ON s.id=cl.stock_id AND s.tenant_id=cl.tenant_id "
                        + "WHERE cl.tenant_id=? AND cl.task_id=? AND cl.logic_del=1 "
                        + "AND NOT EXISTS (SELECT 1 FROM wms_check_task_list t WHERE t.tenant_id=? AND t.task_id=? AND t.stock_id=cl.stock_id)",
                IdWorker.getId(), tenantId, tenantId, taskId, tenantId, taskId);
    }
}
