package com.itxinfei.xfwms.common.base;

/**
 * 资源不存在。由全局异常处理转成 HTTP 404，避免跨租户探测资源是否存在。
 */
public class NotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NotFoundException() {
        super(ErrorCode.NOT_FOUND.getMessage());
    }

    public NotFoundException(String message) {
        super(message);
    }
}
