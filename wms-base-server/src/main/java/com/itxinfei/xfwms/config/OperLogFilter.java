package com.itxinfei.xfwms.config;

import cn.dev33.satoken.stp.StpUtil;
import com.itxinfei.xfwms.service.AuditLogService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 写操作审计：POST/PUT/DELETE 统一落 sys_oper_log，登录单独落 sys_login_log。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class OperLogFilter extends OncePerRequestFilter {

    private final AuditLogService auditLogService;

    public OperLogFilter(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String method = request.getMethod();
        if ("GET".equals(method) || "HEAD".equals(method) || "OPTIONS".equals(method)) {
            return true;
        }
        return uri.startsWith("/actuator") || uri.startsWith("/v3/") || uri.startsWith("/swagger")
                || uri.startsWith("/webjars") || uri.equals("/users/login") || uri.equals("/users/logout")
                || uri.equals("/error");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.currentTimeMillis();
        boolean success = true;
        String error = null;
        try {
            chain.doFilter(request, response);
        } catch (Exception e) {
            success = false;
            error = e.getMessage();
            throw e;
        } finally {
            Long tenantId = null;
            Long userId = null;
            String username = null;
            try {
                if (StpUtil.isLogin()) {
                    userId = StpUtil.getLoginIdAsLong();
                    Object tenant = StpUtil.getSession().get("tenantId");
                    tenantId = tenant == null ? null : Long.valueOf(tenant.toString());
                    Object name = StpUtil.getSession().get("username");
                    username = name == null ? null : name.toString();
                }
            } catch (Exception ignored) {
                // 匿名写请求也保留 URI 级审计
            }
            auditLogService.oper(tenantId, userId, username, request.getMethod(), request.getRequestURI(),
                    request.getQueryString(), clientIp(request), response.getStatus(),
                    System.currentTimeMillis() - start, MDC.get("traceId"),
                    success && response.getStatus() < 400, error);
        }
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
