-- M3 审计日志：登录日志、操作日志
-- 2026-11-25

CREATE TABLE IF NOT EXISTS sys_login_log (
  id BIGINT PRIMARY KEY,
  tenant_id BIGINT NULL,
  tenant_code VARCHAR(64) NULL,
  username VARCHAR(64) NULL,
  login_type VARCHAR(16) NULL,
  device_code VARCHAR(64) NULL,
  ip VARCHAR(64) NULL,
  user_agent VARCHAR(512) NULL,
  success TINYINT NOT NULL DEFAULT 0,
  message VARCHAR(512) NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_login_log_time (create_time),
  KEY idx_login_log_user (tenant_code, username, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录日志';

CREATE TABLE IF NOT EXISTS sys_oper_log (
  id BIGINT PRIMARY KEY,
  tenant_id BIGINT NULL,
  user_id BIGINT NULL,
  username VARCHAR(64) NULL,
  method VARCHAR(8) NULL,
  uri VARCHAR(255) NULL,
  query_string VARCHAR(1024) NULL,
  ip VARCHAR(64) NULL,
  status INT NULL,
  cost_ms BIGINT NULL,
  trace_id VARCHAR(64) NULL,
  success TINYINT NOT NULL DEFAULT 1,
  error_msg VARCHAR(512) NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_oper_log_time (create_time),
  KEY idx_oper_log_user (tenant_id, username, create_time),
  KEY idx_oper_log_trace (trace_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志';
