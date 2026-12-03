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
@TableName("wms_picking")
@Schema(description = "拣货任务")
public class PickingEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("code") private String code;
    @TableField("master_id") private Long masterId;
    @TableField("outbound_code") private String outboundCode;
    @TableField("warehouse_id") private Long warehouseId;
    @TableField("warehouse_name") private String warehouseName;
    @TableField("owner_id") private Long ownerId;
    @TableField("owner_name") private String ownerName;
    @TableField("area_id") private Long areaId;
    @TableField("area_name") private String areaName;
    @TableField("wave_code") private String waveCode;
    @TableField("picking_num") private BigDecimal pickingNum;
    @TableField("real_num") private BigDecimal realNum;
    @TableField("difference_num") private BigDecimal differenceNum;
    @TableField("person_name") private String personName;
    @TableField("status") private Integer status;
    @TableField("completion_time") private LocalDateTime completionTime;
    @TableField("remark") private String remark;
}