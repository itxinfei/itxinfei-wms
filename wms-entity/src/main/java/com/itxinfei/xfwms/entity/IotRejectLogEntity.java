package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_iot_reject_log")
public class IotRejectLogEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @TableField("device_code") private String deviceCode;
    @TableField("topic") private String topic;
    @TableField("payload") private String payload;
    @TableField("reason") private String reason;
}
