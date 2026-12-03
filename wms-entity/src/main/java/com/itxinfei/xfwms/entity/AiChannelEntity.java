package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * AI 模型通道。provider 是厂商预设 id，protocol 是实际接口协议；priority 越小越先调用。
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_ai_channel")
public class AiChannelEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @TableField("name") private String name;
    @TableField("provider") private String provider;
    @TableField("protocol") private String protocol;
    @TableField("base_url") private String baseUrl;
    @TableField("api_key") private String apiKey;
    @TableField("model") private String model;
    @TableField("priority") private Integer priority;
    @TableField("enabled") private Boolean enabled;
    @TableField("timeout_seconds") private Integer timeoutSeconds;
    @TableField("temperature") private BigDecimal temperature;
    @TableField("remark") private String remark;
    @TableField("last_status") private String lastStatus;
    @TableField("last_error") private String lastError;
    @TableField("last_checked_time") private LocalDateTime lastCheckedTime;
}
