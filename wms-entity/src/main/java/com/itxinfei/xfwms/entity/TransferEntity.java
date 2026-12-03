package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_transfer")
@Schema(description = "跨仓调拨单")
public class TransferEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("code") private String code;
    @TableField("source_warehouse_id") private Long sourceWarehouseId;
    @TableField("source_warehouse_name") private String sourceWarehouseName;
    @TableField("target_warehouse_id") private Long targetWarehouseId;
    @TableField("target_warehouse_name") private String targetWarehouseName;
    @TableField("owner_id") private Long ownerId;
    @TableField("owner_name") private String ownerName;
    /** 1 待执行 / 2 已完成 / 3 已取消 */
    @TableField("status") private Integer status;
    @TableField("item_num") private Integer itemNum;
    @TableField("total_qty") private BigDecimal totalQty;
    @TableField("remark") private String remark;
    @TableField("complete_time") private LocalDateTime completeTime;
}
