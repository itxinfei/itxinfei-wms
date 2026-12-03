package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_alarm_rule")
public class AlarmRuleEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @TableField("name") private String name;
    @TableField("device_type") private String deviceType;
    @TableField("warehouse_id") private Long warehouseId;
    @TableField("area_id") private Long areaId;
    @TableField("metric") private String metric;
    @TableField("operator") private String operator;
    @TableField("threshold") private BigDecimal threshold;
    @TableField("duration_sec") private Integer durationSec;
    @TableField("level") private String level;
    @TableField("dedup_minutes") private Integer dedupMinutes;
    @TableField("notify_channels") private String notifyChannels;
    @TableField("enabled") private Integer enabled;
}
