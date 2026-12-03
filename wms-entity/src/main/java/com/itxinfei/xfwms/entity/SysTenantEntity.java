package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 租户
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("sys_tenant")
@Schema(description = "租户")
public class SysTenantEntity extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "租户编码，登录时输入")
    @TableField("code")
    private String code;

    @Schema(description = "租户名称")
    @TableField("name")
    private String name;

    @Schema(description = "联系人")
    @TableField("contact")
    private String contact;

    @Schema(description = "联系电话")
    @TableField("phone")
    private String phone;

    @Schema(description = "状态 0 停用 1 启用")
    @TableField("status")
    private Integer status;

    @Schema(description = "到期时间，null 表示长期")
    @TableField("expire_time")
    private java.time.LocalDateTime expireTime;

    @Schema(description = "最大用户数")
    @TableField("max_user")
    private Integer maxUser;

    @Schema(description = "最大仓库数")
    @TableField("max_warehouse")
    private Integer maxWarehouse;

    @Schema(description = "AI 租户日配额")
    @TableField("ai_daily_quota")
    private Integer aiDailyQuota;

    @Schema(description = "AI 用户日配额")
    @TableField("ai_user_daily_quota")
    private Integer aiUserDailyQuota;
}
