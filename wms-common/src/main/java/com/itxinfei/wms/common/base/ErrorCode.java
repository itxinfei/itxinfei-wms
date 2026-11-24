package com.itxinfei.wms.common.base;

import lombok.Getter;

/**
 * 错误码分段：1xxx 基础数据、2xxx 入库、3xxx 出库、4xxx 盘点、5xxx 库存、6xxx 租户/权限、7xxx AI、8xxx IOT。
 */
@Getter
public enum ErrorCode {

    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无访问权限"),
    NOT_FOUND(404, "数据不存在"),
    CONFLICT(409, "数据状态已变化"),
    SERVER_ERROR(500, "系统异常"),

    DATA_EXISTS(1001, "数据已存在"),
    PARAM_INVALID(1002, "参数校验失败"),
    DATA_NOT_FOUND(1003, "数据不存在"),

    TENANT_REQUIRED(6001, "缺少租户上下文"),
    TENANT_NOT_EXIST(6002, "租户不存在"),
    LOGIN_FAILED(6003, "用户名或密码错误"),
    NO_PERMISSION(6004, "无权访问该功能"),
    TENANT_DISABLED(6005, "租户已停用"),
    DEVICE_NOT_AUTH(6006, "设备未授权");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
