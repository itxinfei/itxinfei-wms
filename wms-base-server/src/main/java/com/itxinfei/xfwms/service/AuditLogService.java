package com.itxinfei.xfwms.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.itxinfei.xfwms.common.base.SensitiveMask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * 审计落库。失败不影响主流程，只记 warn。
 */
@Slf4j
@Service
public class AuditLogService {

    private final JdbcTemplate jdbcTemplate;

    public AuditLogService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void login(Long tenantId, String tenantCode, String username, String loginType, String deviceCode,
                      String ip, String userAgent, boolean success, String message) {
        try {
            jdbcTemplate.update("INSERT INTO sys_login_log (id,tenant_id,tenant_code,username,login_type,device_code,ip,user_agent,success,message,create_time) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                    IdWorker.getId(), tenantId, cut(tenantCode, 64), cut(username, 64), cut(loginType, 16),
                    cut(deviceCode, 64), cut(ip, 64), cut(userAgent, 512), success ? 1 : 0, cut(SensitiveMask.text(message), 512),
                    Timestamp.valueOf(LocalDateTime.now()));
        } catch (Exception e) {
            log.warn("登录日志落库失败: {}", e.getMessage());
        }
    }

    public void oper(Long tenantId, Long userId, String username, String method, String uri, String query,
                     String ip, int status, long costMs, String traceId, boolean success, String errorMsg) {
        try {
            jdbcTemplate.update("INSERT INTO sys_oper_log (id,tenant_id,user_id,username,method,uri,query_string,ip,status,cost_ms,trace_id,success,error_msg,create_time) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    IdWorker.getId(), tenantId, userId, cut(username, 64), cut(method, 8), cut(uri, 255),
                    cut(SensitiveMask.text(query), 1024), cut(ip, 64), status, costMs, cut(traceId, 64), success ? 1 : 0,
                    cut(SensitiveMask.text(errorMsg), 512), Timestamp.valueOf(LocalDateTime.now()));
        } catch (Exception e) {
            log.warn("操作日志落库失败: {}", e.getMessage());
        }
    }

    private String cut(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
