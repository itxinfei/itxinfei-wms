package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_alarm_record")
public class AlarmRecordEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @TableField("rule_id") private Long ruleId;
    @TableField("rule_name") private String ruleName;
    @TableField("device_id") private Long deviceId;
    @TableField("device_code") private String deviceCode;
    @TableField("metric") private String metric;
    @TableField("level") private String level;
    @TableField("status") private String status;
    @TableField("trigger_value") private BigDecimal triggerValue;
    @TableField("trigger_time") private LocalDateTime triggerTime;
    @TableField("ack_user") private Long ackUser;
    @TableField("ack_name") private String ackName;
    @TableField("ack_time") private LocalDateTime ackTime;
    @TableField("recover_time") private LocalDateTime recoverTime;
    @TableField("close_user") private Long closeUser;
    @TableField("close_name") private String closeName;
    @TableField("close_time") private LocalDateTime closeTime;
    @TableField("close_reason") private String closeReason;
    @TableField("message") private String message;
}
