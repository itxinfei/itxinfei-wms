package com.itxinfei.wms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.wms.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * AI 模型通道。一条记录是一个 OpenAI 兼容服务；priority 越小越先调用。
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_ai_channel")
public class AiChannelEntity extends BaseEntity {
    private static final long serialVersionUID = 1L;

    @TableField("name") private String name;
    @TableField("provider") private String provider;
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
