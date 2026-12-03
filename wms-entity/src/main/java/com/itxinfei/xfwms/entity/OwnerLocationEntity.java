package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_owner_location")
@Schema(description = "货主授权库位")
public class OwnerLocationEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @TableField("owner_id") private Long ownerId;
    @TableField("owner_code") private String ownerCode;
    @TableField("owner_name") private String ownerName;
    @TableField("warehouse_id") private Long warehouseId;
    @TableField("warehouse_name") private String warehouseName;
    @TableField("area_id") private Long areaId;
    @TableField("area_name") private String areaName;
    @TableField("location_id") private Long locationId;
    @TableField("location_code") private String locationCode;
    @TableField("location_name") private String locationName;
    @TableField("status") private Integer status;
    @TableField("remark") private String remark;
}
