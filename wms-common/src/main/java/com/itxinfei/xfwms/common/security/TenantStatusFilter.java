package com.itxinfei.xfwms.common.security;

import cn.dev33.satoken.stp.StpUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 每条已登录请求校验租户状态与到期时间，结果缓存 60 秒。
 * 租户停用/到期立即踢出会话并返回业务码 6005，避免靠重启或重新登录才生效。
 */
@Slf4j
@Component
public class TenantStatusFilter extends OncePerRequestFilter {

    private static final Duration CACHE_TTL = Duration.ofSeconds(60);
    private static final String CACHE_PREFIX = "tenant:status:";

    private final JdbcTemplate jdbcTemplate;
    private final StringRedisTemplate redisTemplate;

    public TenantStatusFilter(JdbcTemplate jdbcTemplate, StringRedisTemplate redisTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.redisTemplate = redisTemplate;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri == null) {
            return true;
        }
        return uri.startsWith("/users/login")
                || uri.startsWith("/users/logout")
                || uri.startsWith("/auth/")
                || uri.startsWith("/actuator/")
                || uri.startsWith("/v3/api-docs")
                || uri.startsWith("/swagger-ui");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Object tenantId;
        try {
            if (!StpUtil.isLogin()) {
                chain.doFilter(request, response);
                return;
            }
            tenantId = StpUtil.getSession().get(TenantInterceptor.SESSION_TENANT_ID);
        } catch (Exception e) {
            chain.doFilter(request, response);
            return;
        }
        if (tenantId == null) {
            chain.doFilter(request, response);
            return;
        }
        long id = Long.parseLong(tenantId.toString());
        String cacheKey = CACHE_PREFIX + id;
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if ("OK".equals(cached)) {
                chain.doFilter(request, response);
                return;
            }
            if (cached != null && cached.startsWith("DISABLED:")) {
                reject(response, cached.substring("DISABLED:".length()));
                return;
            }
        } catch (Exception ignored) {
            // Redis 不可用则继续查库，保证安全校验不被缓存故障绕过
        }

        String reason = loadDisabledReason(id);
        try {
            redisTemplate.opsForValue().set(cacheKey,
                    reason == null ? "OK" : "DISABLED:" + reason, CACHE_TTL);
        } catch (Exception ignored) {
            // 缓存失败不影响本次判定
        }
        if (reason != null) {
            reject(response, reason);
            return;
        }
        chain.doFilter(request, response);
    }

    private String loadDisabledReason(long tenantId) {
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "select status, expire_time from sys_tenant where id = ? and logic_del = 1", tenantId);
            if (rows.isEmpty()) {
                return "租户不存在";
            }
            Map<String, Object> row = rows.get(0);
            Object status = row.get("status");
            if (status == null || ((Number) status).intValue() != 1) {
                return "租户已停用";
            }
            Object expire = row.get("expire_time");
            if (expire != null) {
                LocalDateTime expireTime = expire instanceof Timestamp timestamp
                        ? timestamp.toLocalDateTime()
                        : LocalDateTime.parse(String.valueOf(expire).replace(' ', 'T'));
                if (expireTime.isBefore(LocalDateTime.now())) {
                    return "租户已到期";
                }
            }
            return null;
        } catch (Exception e) {
            log.warn("租户状态校验失败 tenantId={}, {}", tenantId, e.getMessage());
            return null;
        }
    }

    private void reject(HttpServletResponse response, String message) throws IOException {
        try {
            StpUtil.logout();
        } catch (Exception ignored) {
            // 会话已失效时无需重复清理
        }
        response.setStatus(HttpServletResponse.SC_OK);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":6005,\"message\":\"" + message.replace("\"", "") + "\",\"data\":null}");
    }
}
