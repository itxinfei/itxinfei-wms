package com.itxinfei.xfwms.common.security;

import cn.dev33.satoken.stp.StpUtil;
import com.itxinfei.xfwms.common.tenant.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 从 sa-token 会话取租户写入上下文，请求结束必须清理。
 */
public class TenantInterceptor implements HandlerInterceptor {

    public static final String SESSION_TENANT_ID = "tenantId";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        try {
            if (StpUtil.isLogin()) {
                Object tenantId = StpUtil.getSession().get(SESSION_TENANT_ID);
                if (tenantId != null) {
                    TenantContext.set(Long.valueOf(tenantId.toString()));
                }
            }
        } catch (Exception ignored) {
            // 未登录或会话不可用时保持空上下文，由后续业务自行校验
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        TenantContext.clear();
    }
}
