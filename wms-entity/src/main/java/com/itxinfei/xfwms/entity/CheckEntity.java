package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_check")
@Schema(description = "盘点单")
public class CheckEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("code") private String code;
    @TableField("type") private String type;
    @TableField("dimension") private String dimension;
    @TableField("warehouse_id") private Long warehouseId;
    @TableField("warehouse_code") private String warehouseCode;
    @TableField("warehouse_name") private String warehouseName;
    @TableField("area_id") private Long areaId;
    @TableField("area_name") private String areaName;
    @TableField("owner_id") private Long ownerId;
    @TableField("owner_name") private String ownerName;
    @TableField("goods_total") private Integer goodsTotal;
    @TableField("location_total") private Integer locationTotal;
    @TableField("blind") private Boolean blind;
    @TableField("plan_check_time") private LocalDateTime planCheckTime;
    @TableField("status") private Integer status;
    @TableField("reason") private String reason;
    @TableField("remark") private String remark;
}
