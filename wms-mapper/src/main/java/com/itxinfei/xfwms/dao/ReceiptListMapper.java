package com.itxinfei.xfwms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfwms.entity.ReceiptListEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;

@Mapper
public interface ReceiptListMapper extends BaseMapper<ReceiptListEntity> {

    /**
     * 实收/破损数量原子累加，并把“收货数量+破损数量不超过计划”作为更新条件。
     * 返回 0 表示并发下已被其他请求改写，或会超收。
     */
    @Update("update wms_receipt_list set received_num = received_num + #{num}, " +
            "damaged_num = damaged_num + #{damaged}, " +
            "receiving_id = coalesce(receiving_id, #{receivingId}), " +
            "batch_no = coalesce(#{batchNo}, batch_no), " +
            "produce_date = coalesce(#{produceDate}, produce_date), " +
            "version = version + 1 " +
            "where id = #{id} and logic_del = 1 " +
            "and (receiving_id is null or receiving_id = #{receivingId}) " +
            "and received_num + damaged_num + #{num} + #{damaged} <= plan_num")
    int addReceived(@Param("id") Long id,
                    @Param("receivingId") Long receivingId,
                    @Param("num") int num,
                    @Param("damaged") int damaged,
                    @Param("batchNo") String batchNo,
                    @Param("produceDate") LocalDate produceDate);
}
