package com.itxinfei.xfwms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfwms.entity.ReceiptEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ReceiptMapper extends BaseMapper<ReceiptEntity> {

    @Update("update wms_receipt set received_num = received_num + #{num}, version = version + 1 " +
            "where id = #{id} and status = 2 and logic_del = 1")
    int addReceivedNum(@Param("id") Long id, @Param("num") int num);

    /**
     * 串行化同一入库单下多个收货/上架任务的收尾判断，避免并发完成时谁都不更新主单状态。
     */
    @Select("select * from wms_receipt where id = #{id} and logic_del = 1 for update")
    ReceiptEntity selectByIdForUpdate(@Param("id") Long id);

    @Update("update wms_receipt set status = 4, version = version + 1 " +
            "where id = #{id} and status = 2 and logic_del = 1 " +
            "and not exists (select 1 from wms_receiving r where r.receipt_id = #{id} " +
            "and r.status in (0, 1) and r.logic_del = 1)")
    int markReceivedIfAllDone(@Param("id") Long id);

    @Update("update wms_receipt set status = 6, version = version + 1 " +
            "where id = #{id} and status = 5 and logic_del = 1 " +
            "and not exists (select 1 from wms_grounding g where g.receipt_id = #{id} " +
            "and g.status in (0, 1) and g.logic_del = 1)")
    int markGroundedIfAllDone(@Param("id") Long id);
}
