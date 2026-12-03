package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 看板快照。表结构不含 logic_del/version，不能继承 BaseEntity，否则查询会拼出不存在字段。
 */
@Data
@TableName("wms_dashboard_snapshot")
@Schema(description = "看板快照")
public class DashboardSnapshotEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @TableField("tenant_id")
    private Long tenantId;

    @TableField("snapshot_date")
    private LocalDate snapshotDate;

    @TableField("metric")
    private String metric;

    @TableField("metric_name")
    private String metricName;

    @TableField("value")
    private BigDecimal value;

    @TableField("payload")
    private String payload;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
