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
@TableName("wms_device_command")
public class DeviceCommandEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @TableField("device_id") private Long deviceId;
    @TableField("device_code") private String deviceCode;
    @TableField("command") private String command;
    @TableField("payload") private String payload;
    @TableField("status") private String status;
    @TableField("error_message") private String errorMessage;
    @TableField("sent_time") private LocalDateTime sentTime;
    @TableField("ack_time") private LocalDateTime ackTime;
    @TableField("ack_payload") private String ackPayload;
}
