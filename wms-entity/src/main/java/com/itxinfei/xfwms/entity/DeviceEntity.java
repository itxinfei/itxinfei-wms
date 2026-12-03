package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_device")
public class DeviceEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @TableField("device_code") private String deviceCode;
    @TableField("device_name") private String deviceName;
    @TableField("device_type") private String deviceType;
    @TableField("warehouse_id") private Long warehouseId;
    @TableField("warehouse_name") private String warehouseName;
    @TableField("area_id") private Long areaId;
    @TableField("area_name") private String areaName;
    @TableField("location_id") private Long locationId;
    @TableField("location_code") private String locationCode;
    @TableField("protocol") private String protocol;
    @TableField("secret") private String secret;
    @TableField("status") private Integer status;
    @TableField("last_heartbeat") private LocalDateTime lastHeartbeat;
    @TableField("firmware") private String firmware;
    @TableField("remark") private String remark;
}
