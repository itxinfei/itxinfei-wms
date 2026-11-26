package com.itxinfei.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.wms.entity.StockEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

@Mapper
public interface StockMapper extends BaseMapper<StockEntity> {

    @Update("update wms_stock set frozen = frozen + #{qty}, free = free - #{qty}, version = version + 1 " +
            "where id = #{id} and free >= #{qty} and logic_del = 1 " +
            "and not exists (select 1 from wms_location_lock l where l.location_id = #{locationId} " +
            "and l.status = 1 and l.logic_del = 1)")
    int freeze(@Param("id") Long id, @Param("locationId") Long locationId, @Param("qty") BigDecimal qty);

    @Update("update wms_stock set total = total - #{qty}, frozen = frozen - #{qty}, version = version + 1 " +
            "where id = #{id} and total >= #{qty} and frozen >= #{qty} and logic_del = 1 " +
            "and not exists (select 1 from wms_location_lock l where l.location_id = #{locationId} " +
            "and l.status = 1 and l.logic_del = 1)")
    int deduct(@Param("id") Long id, @Param("locationId") Long locationId, @Param("qty") BigDecimal qty);

    @Update("update wms_stock set frozen = frozen - #{qty}, free = free + #{qty}, version = version + 1 " +
            "where id = #{id} and frozen >= #{qty} and logic_del = 1")
    int unfreeze(@Param("id") Long id, @Param("qty") BigDecimal qty);

    @Update("update wms_stock set manual_frozen = manual_frozen + #{qty}, frozen = frozen + #{qty}, " +
            "free = free - #{qty}, version = version + 1 " +
            "where id = #{id} and status = 1 and free >= #{qty} and logic_del = 1 " +
            "and not exists (select 1 from wms_location_lock l where l.location_id = #{locationId} " +
            "and l.status = 1 and l.logic_del = 1)")
    int freezeManual(@Param("id") Long id, @Param("locationId") Long locationId, @Param("qty") BigDecimal qty);

    @Update("update wms_stock set manual_frozen = manual_frozen - #{qty}, frozen = frozen - #{qty}, " +
            "free = free + #{qty}, version = version + 1 " +
            "where id = #{id} and manual_frozen >= #{qty} and frozen >= #{qty} and logic_del = 1")
    int unfreezeManual(@Param("id") Long id, @Param("qty") BigDecimal qty);
}
