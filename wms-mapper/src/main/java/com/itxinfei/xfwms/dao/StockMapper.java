package com.itxinfei.xfwms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfwms.entity.StockEntity;
import org.apache.ibatis.annotations.Insert;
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
            "where id = #{id} and status = 1 and manual_frozen >= #{qty} and frozen >= #{qty} and logic_del = 1 " +
            "and not exists (select 1 from wms_location_lock l where l.location_id = #{locationId} " +
            "and l.status = 1 and l.logic_del = 1)")
    int unfreezeManual(@Param("id") Long id, @Param("locationId") Long locationId, @Param("qty") BigDecimal qty);

    /**
     * 收货/上架入库的原子累加：同唯一键的库存行存在时直接加数量，避免并发读改写丢量。
     */
    @Insert("insert into wms_stock (id, tenant_id, warehouse_id, warehouse_name, area_id, area_name, " +
            "location_id, location_code, location_name, owner_id, owner_code, owner_name, goods_id, goods_code, " +
            "goods_name, goods_type_id, batch_no, produce_date, expire_date, total, frozen, manual_frozen, free, status, remark, " +
            "create_time, update_time, logic_del, version) values (" +
            "#{stock.id}, #{stock.tenantId}, #{stock.warehouseId}, #{stock.warehouseName}, #{stock.areaId}, " +
            "#{stock.areaName}, #{stock.locationId}, #{stock.locationCode}, #{stock.locationName}, " +
            "#{stock.ownerId}, #{stock.ownerCode}, #{stock.ownerName}, #{stock.goodsId}, #{stock.goodsCode}, " +
            "#{stock.goodsName}, #{stock.goodsTypeId}, #{stock.batchNo}, #{stock.produceDate}, #{stock.expireDate}, #{totalQty}, #{frozenQty}, 0, " +
            "#{freeQty}, #{stock.status}, #{stock.remark}, now(), now(), 1, 0) " +
            "on duplicate key update total = total + #{totalQty}, frozen = frozen + #{frozenQty}, " +
            "free = free + #{freeQty}, produce_date = coalesce(VALUES(produce_date), produce_date), " +
            "expire_date = coalesce(VALUES(expire_date), expire_date), update_time = now(), version = version + 1")
    int upsertInboundStock(@Param("stock") StockEntity stock,
                           @Param("totalQty") BigDecimal totalQty,
                           @Param("frozenQty") BigDecimal frozenQty,
                           @Param("freeQty") BigDecimal freeQty);

    /**
     * 待上架库存转可用，条件保证不会扣成负数。
     */
    @Update("update wms_stock set total = total - #{qty}, frozen = frozen - #{qty}, version = version + 1 " +
            "where id = #{id} and status = 0 and total >= #{qty} and frozen >= #{qty} and logic_del = 1")
    int deductPending(@Param("id") Long id, @Param("qty") BigDecimal qty);

    /**
     * 库内加工/拆合投料：从可用库存直接扣减总量与可用量，不经过冻结。
     */
    @Update("update wms_stock set total = total - #{qty}, free = free - #{qty}, version = version + 1 " +
            "where id = #{id} and status = 1 and total >= #{qty} and free >= #{qty} and logic_del = 1 " +
            "and not exists (select 1 from wms_location_lock l where l.location_id = #{locationId} " +
            "and l.status = 1 and l.logic_del = 1)")
    int consumeFree(@Param("id") Long id, @Param("locationId") Long locationId, @Param("qty") BigDecimal qty);

    /**
     * 损益调整：只改总量与可用量，库存恒等式 total = frozen + free 保持成立。
     */
    @Update("update wms_stock set total = total + #{delta}, free = free + #{delta}, " +
            "update_time = now(), version = version + 1 " +
            "where id = #{id} and total + #{delta} >= 0 and free + #{delta} >= 0 and logic_del = 1")
    int adjust(@Param("id") Long id, @Param("delta") BigDecimal delta);
}
