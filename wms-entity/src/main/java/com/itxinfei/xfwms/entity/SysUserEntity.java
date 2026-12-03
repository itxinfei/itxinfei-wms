package com.itxinfei.xfwms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.itxinfei.xfwms.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 用户（M1 简化版：一人一角色，role_code 直接挂在用户上；M3 再拆 sys_role/sys_user_role）
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
@Schema(description = "用户")
public class SysUserEntity extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "登录名")
    @TableField("username")
    private String username;

    @Schema(description = "密码（BCrypt）")
    @TableField("password")
    private String password;

    @Schema(description = "姓名")
    @TableField("name")
    private String name;

    @Schema(description = "头像")
    @TableField("avatar")
    private String avatar;

    @Schema(description = "简介")
    @TableField("introduction")
    private String introduction;

    @Schema(description = "邮箱")
    @TableField("email")
    private String email;

    @Schema(description = "角色编码")
    @TableField("role_code")
    private String roleCode;

    @Schema(description = "状态 0 停用 1 启用")
    @TableField("status")
    private Integer status;
}
