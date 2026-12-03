package com.itxinfei.xfwms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

/**
 * 登录入参。user/pwd 沿用前端字段名，tenantCode 为本期新增。
 */
@Data
@Schema(description = "登录入参")
public class LoginDTO {

    @Schema(description = "登录名")
    @NotEmpty(message = "登录名不能为空")
    private String user;

    @Schema(description = "密码")
    @NotEmpty(message = "密码不能为空")
    private String pwd;

    @Schema(description = "租户编码")
    private String tenantCode;

    @Schema(description = "终端类型：pc / pda")
    private String loginType;

    @Schema(description = "PDA 设备编码（loginType=pda 必填）")
    private String deviceCode;

    @Schema(description = "验证码")
    private String captchaCode;

    @Schema(description = "验证码 key")
    private String captchaKey;
}
