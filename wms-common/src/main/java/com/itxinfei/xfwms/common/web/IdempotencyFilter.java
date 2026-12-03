package com.itxinfei.xfwms.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * 提交类接口幂等：前端在 POST/PUT/DELETE 请求头带 X-Request-Id，
 * 后端 10 分钟内命中同一 key 时直接返回首次响应，避免重复建单/重复扣库存。
 */
@Component
public class IdempotencyFilter extends OncePerRequestFilter {

    private static final Duration TTL = Duration.ofMinutes(10);
    private static final String PREFIX = "wms:idem:";

    private final StringRedisTemplate redisTemplate;

    public IdempotencyFilter(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String method = request.getMethod();
        if (!"POST".equals(method) && !"PUT".equals(method) && !"DELETE".equals(method)) {
            return true;
        }
        String requestId = request.getHeader("X-Request-Id");
        return requestId == null || requestId.isBlank();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String requestId = request.getHeader("X-Request-Id").trim();
        String key = PREFIX + requestId + ":" + request.getMethod() + ":" + request.getRequestURI();

        String cached;
        try {
            cached = redisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            // Redis 不可用时退化为不幂等，但业务不能因此被拒绝
            chain.doFilter(request, response);
            return;
        }
        if (cached != null && !cached.isBlank()) {
            response.setStatus(HttpServletResponse.SC_OK);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(cached);
            return;
        }

        ContentCachingResponseWrapper wrapper = new ContentCachingResponseWrapper(response);
        try {
            chain.doFilter(request, wrapper);
            if (wrapper.getStatus() == HttpServletResponse.SC_OK) {
                String body = new String(wrapper.getContentAsByteArray(), StandardCharsets.UTF_8);
                if (!body.isBlank()) {
                    try {
                        redisTemplate.opsForValue().set(key, body, TTL);
                    } catch (Exception ignored) {
                        // 缓存失败不影响本次业务结果
                    }
                }
            }
        } finally {
            wrapper.copyBodyToResponse();
        }
    }
}
