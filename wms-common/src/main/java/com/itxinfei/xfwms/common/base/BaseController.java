package com.itxinfei.xfwms.common.base;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 控制器基类：统一 success 包装 + 从 query 取分页参数（current/size），与前端既有约定一致。
 */
public abstract class BaseController {

    protected <T> R<T> success(T data) {
        return R.ok(data);
    }

    protected R<Void> success() {
        return R.ok();
    }

    /**
     * 按 id 查询无结果统一抛 404，不再返回 data=null 掩盖越权/不存在差异。
     */
    protected <T> T requireFound(T value) {
        if (value == null) {
            throw new NotFoundException();
        }
        return value;
    }

    protected <T> Page<T> getPage() {
        return new Page<>(longParam("current", 1L), longParam("size", 10L));
    }

    protected String stringParam(String name, String defaultValue) {
        HttpServletRequest request = currentRequest();
        if (request == null) {
            return defaultValue;
        }
        String value = request.getParameter(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private long longParam(String name, long defaultValue) {
        String value = stringParam(name, null);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes == null ? null : attributes.getRequest();
    }
}
