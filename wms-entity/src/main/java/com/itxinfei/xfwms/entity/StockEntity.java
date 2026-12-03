package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_stock")
@Schema(description = "实时库存")
public class StockEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("warehouse_id") private Long warehouseId;
    @TableField("warehouse_name") private String warehouseName;
    @TableField("area_id") private Long areaId;
    @TableField("area_name") private String areaName;
    @TableField("location_id") private Long locationId;
    @TableField("location_code") private String locationCode;
    @TableField("location_name") private String locationName;
    @TableField("owner_id") private Long ownerId;
    @TableField("owner_code") private String ownerCode;
    @TableField("owner_name") private String ownerName;
    @TableField("goods_id") private Long goodsId;
    @TableField("goods_code") private String goodsCode;
    @TableField("goods_name") private String goodsName;
    @TableField("goods_type_id") private Long goodsTypeId;
    @TableField("batch_no") private String batchNo;
    @TableField("produce_date") private LocalDate produceDate;
    @TableField("expire_date") private LocalDate expireDate;
    @TableField("total") private BigDecimal total;
    @TableField("frozen") private BigDecimal frozen;
    @TableField("manual_frozen") private BigDecimal manualFrozen;
    @TableField("free") private BigDecimal free;
    @TableField("status") private Integer status;
    @TableField("remark") private String remark;
}