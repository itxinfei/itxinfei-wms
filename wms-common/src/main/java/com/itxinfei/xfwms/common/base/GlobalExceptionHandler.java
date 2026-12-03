package com.itxinfei.xfwms.common.base;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import cn.dev33.satoken.exception.NotRoleException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常。业务错误返回 HTTP 200 + 业务码；认证错误返回 401，前端据此清 token 重新登录。
 */
@Slf4j
@RestControllerAdvice(basePackages = "com.itxinfei.xfwms")
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public R<Void> handleBiz(BizException e, HttpServletRequest request) {
        return R.<Void>fail(e.getCode(), e.getMessage()).withPath(request.getRequestURI());
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<R<Void>> handleNotFound(NotFoundException e, HttpServletRequest request) {
        R<Void> body = R.<Void>fail(ErrorCode.NOT_FOUND.getCode(), e.getMessage())
                .withPath(request.getRequestURI());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public R<Void> handleValid(Exception e, HttpServletRequest request) {
        FieldError fieldError = null;
        if (e instanceof MethodArgumentNotValidException ex) {
            fieldError = ex.getBindingResult().getFieldError();
        } else if (e instanceof BindException ex) {
            fieldError = ex.getBindingResult().getFieldError();
        }
        String message = fieldError == null ? "参数校验失败" : fieldError.getDefaultMessage();
        return R.<Void>fail(ErrorCode.PARAM_INVALID.getCode(), message).withPath(request.getRequestURI());
    }

    @ExceptionHandler(NotLoginException.class)
    public ResponseEntity<R<Void>> handleNotLogin(NotLoginException e, HttpServletRequest request) {
        R<Void> body = R.<Void>fail(ErrorCode.UNAUTHORIZED).withPath(request.getRequestURI());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    @ExceptionHandler({NotPermissionException.class, NotRoleException.class})
    public ResponseEntity<R<Void>> handleNoPermission(Exception e, HttpServletRequest request) {
        R<Void> body = R.<Void>fail(ErrorCode.NO_PERMISSION).withPath(request.getRequestURI());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public R<Void> handleDuplicateKey(DuplicateKeyException e, HttpServletRequest request) {
        log.warn("唯一键冲突: {}", e.getMessage());
        String message = "数据已存在";
        String raw = e.getMessage();
        if (raw != null && raw.contains("Duplicate entry '") && raw.contains("' for key")) {
            String value = raw.split("Duplicate entry '")[1].split("' for key")[0];
            message = value + " 已存在";
        }
        return R.<Void>fail(ErrorCode.DATA_EXISTS.getCode(), message).withPath(request.getRequestURI());
    }

    @ExceptionHandler(Exception.class)
    public R<Void> handleOther(Exception e, HttpServletRequest request) {
        log.error("未捕获异常: {} {}", request.getMethod(), request.getRequestURI(), e);
        return R.<Void>fail(ErrorCode.SERVER_ERROR).withPath(request.getRequestURI());
    }
}
