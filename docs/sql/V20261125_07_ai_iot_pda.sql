-- V20261125_07_ai_iot_pda.sql
-- M3/M4：PDA 提交幂等、AI 调用审计、IOT 设备/规则/报警

ALTER TABLE sys_tenant
  ADD COLUMN ai_daily_quota INT NOT NULL DEFAULT 500 COMMENT 'AI 租户日配额（次）',
  ADD COLUMN ai_user_daily_quota INT NOT NULL DEFAULT 50 COMMENT 'AI 用户日配额（次）';

CREATE TABLE IF NOT EXISTS wms_pda_submit_log (
  id BIGINT NOT NULL PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  client_seq VARCHAR(64) NOT NULL COMMENT '设备码+时间戳+自增',
  task_type VARCHAR(20) NOT NULL COMMENT 'receiving/grounding/picking/handover/check',
  task_id BIGINT NULL,
  result_json JSON NULL,
  create_user BIGINT NULL,
  create_name VARCHAR(50) NULL,
  create_time DATETIME NULL,
  update_user BIGINT NULL,
  update_name VARCHAR(50) NULL,
  update_time DATETIME NULL,
  logic_del TINYINT NOT NULL DEFAULT 1,
  version INT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_tenant_client_seq (tenant_id, client_seq),
  KEY idx_task (tenant_id, task_type, task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='PDA 提交幂等记录';

CREATE TABLE IF NOT EXISTS ai_call_log (
  id BIGINT NOT NULL PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  scene VARCHAR(20) NULL COMMENT 'S1-S5/chat',
  question TEXT NULL,
  tool_calls JSON NULL,
  answer_summary VARCHAR(1000) NULL,
  prompt_tokens INT NULL,
  completion_tokens INT NULL,
  cost_ms INT NULL,
  status VARCHAR(20) NULL COMMENT 'SUCCESS/FAILED/RATE_LIMITED',
  trace_id VARCHAR(64) NULL,
  create_user BIGINT NULL,
  create_name VARCHAR(50) NULL,
  create_time DATETIME NULL,
  update_user BIGINT NULL,
  update_name VARCHAR(50) NULL,
  update_time DATETIME NULL,
  logic_del TINYINT NOT NULL DEFAULT 1,
  version INT NOT NULL DEFAULT 0,
  KEY idx_tenant_time (tenant_id, create_time),
  KEY idx_scene (tenant_id, scene, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI 调用审计';

CREATE TABLE IF NOT EXISTS wms_device (
  id BIGINT NOT NULL PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  device_code VARCHAR(64) NOT NULL COMMENT '设备编码，租户内唯一',
  device_name VARCHAR(100) NULL,
  device_type VARCHAR(20) NOT NULL COMMENT 'ENV_SENSOR/PDA/GATEWAY/PRINTER/CAMERA/OTHER',
  warehouse_id BIGINT NULL,
  warehouse_name VARCHAR(100) NULL,
  area_id BIGINT NULL,
  area_name VARCHAR(100) NULL,
  location_id BIGINT NULL,
  location_code VARCHAR(50) NULL,
  protocol VARCHAR(20) NOT NULL DEFAULT 'MQTT',
  secret VARCHAR(100) NULL COMMENT '设备接入密钥，一机一密',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1在线 0离线 2停用 3报修',
  last_heartbeat DATETIME NULL,
  firmware VARCHAR(100) NULL,
  remark VARCHAR(255) NULL,
  create_user BIGINT NULL,
  create_name VARCHAR(50) NULL,
  create_time DATETIME NULL,
  update_user BIGINT NULL,
  update_name VARCHAR(50) NULL,
  update_time DATETIME NULL,
  logic_del TINYINT NOT NULL DEFAULT 1,
  version INT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_tenant_device (tenant_id, device_code),
  KEY idx_area (tenant_id, area_id, device_type),
  KEY idx_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IOT 设备';

CREATE TABLE IF NOT EXISTS wms_alarm_rule (
  id BIGINT NOT NULL PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  name VARCHAR(100) NOT NULL,
  device_type VARCHAR(20) NULL,
  warehouse_id BIGINT NULL,
  area_id BIGINT NULL,
  metric VARCHAR(30) NOT NULL,
  operator VARCHAR(10) NOT NULL COMMENT 'gt/lt/eq/ne',
  threshold DECIMAL(18,3) NOT NULL,
  duration_sec INT NOT NULL DEFAULT 0,
  level VARCHAR(10) NOT NULL DEFAULT 'P3' COMMENT 'P1/P2/P3',
  dedup_minutes INT NOT NULL DEFAULT 5,
  notify_channels VARCHAR(100) NOT NULL DEFAULT 'station',
  enabled TINYINT NOT NULL DEFAULT 1,
  create_user BIGINT NULL,
  create_name VARCHAR(50) NULL,
  create_time DATETIME NULL,
  update_user BIGINT NULL,
  update_name VARCHAR(50) NULL,
  update_time DATETIME NULL,
  logic_del TINYINT NOT NULL DEFAULT 1,
  version INT NOT NULL DEFAULT 0,
  KEY idx_scope (tenant_id, device_type, area_id),
  KEY idx_enabled (tenant_id, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IOT 报警规则';

CREATE TABLE IF NOT EXISTS wms_alarm_record (
  id BIGINT NOT NULL PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  rule_id BIGINT NOT NULL,
  rule_name VARCHAR(100) NULL,
  device_id BIGINT NULL,
  device_code VARCHAR(64) NULL,
  metric VARCHAR(30) NULL,
  level VARCHAR(10) NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'TRIGGERED' COMMENT 'TRIGGERED/ACKED/RECOVERED/CLOSED',
  trigger_value DECIMAL(18,3) NULL,
  trigger_time DATETIME NOT NULL,
  ack_user BIGINT NULL,
  ack_name VARCHAR(50) NULL,
  ack_time DATETIME NULL,
  recover_time DATETIME NULL,
  close_user BIGINT NULL,
  close_name VARCHAR(50) NULL,
  close_time DATETIME NULL,
  close_reason VARCHAR(255) NULL,
  message VARCHAR(255) NULL,
  create_user BIGINT NULL,
  create_name VARCHAR(50) NULL,
  create_time DATETIME NULL,
  update_user BIGINT NULL,
  update_name VARCHAR(50) NULL,
  update_time DATETIME NULL,
  logic_del TINYINT NOT NULL DEFAULT 1,
  version INT NOT NULL DEFAULT 0,
  KEY idx_status_time (tenant_id, status, trigger_time),
  KEY idx_device (tenant_id, device_id, trigger_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IOT 报警记录';

CREATE TABLE IF NOT EXISTS wms_iot_reject_log (
  id BIGINT NOT NULL PRIMARY KEY,
  tenant_id BIGINT NULL,
  device_code VARCHAR(64) NULL,
  topic VARCHAR(255) NULL,
  payload VARCHAR(1000) NULL,
  reason VARCHAR(255) NULL,
  create_user BIGINT NULL,
  create_name VARCHAR(50) NULL,
  create_time DATETIME NULL,
  update_user BIGINT NULL,
  update_name VARCHAR(50) NULL,
  update_time DATETIME NULL,
  logic_del TINYINT NOT NULL DEFAULT 1,
  version INT NOT NULL DEFAULT 0,
  KEY idx_time (tenant_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IOT 拒绝报文日志';

INSERT INTO wms_device (id, tenant_id, device_code, device_name, device_type, warehouse_id, warehouse_name, area_id, area_name, protocol, secret, status, firmware, create_time, logic_del, version)
VALUES (900000000000000101, 2125109264488890369, 'DEV-0001', '测试PDA-01', 'PDA', 2125144735953084418, 'WH-T1 测试仓', NULL, NULL, 'MQTT', 'pda-secret-0001', 0, '1.0.0', NOW(), 1, 0)
ON DUPLICATE KEY UPDATE device_name=VALUES(device_name);

INSERT INTO wms_device (id, tenant_id, device_code, device_name, device_type, warehouse_id, warehouse_name, area_id, area_name, protocol, secret, status, firmware, create_time, logic_del, version)
VALUES (900000000000000102, 2125109264488890369, 'DEV-0002', '测试PDA-02', 'PDA', 2125144735953084418, 'WH-T1 测试仓', NULL, NULL, 'MQTT', 'pda-secret-0002', 0, '1.0.0', NOW(), 1, 0)
ON DUPLICATE KEY UPDATE device_name=VALUES(device_name);

INSERT INTO wms_device (id, tenant_id, device_code, device_name, device_type, warehouse_id, warehouse_name, area_id, area_name, protocol, secret, status, firmware, create_time, logic_del, version)
VALUES (900000000000000103, 2125109264488890369, 'ENV-0001', 'A区温湿度', 'ENV_SENSOR', 2125144735953084418, 'WH-T1 测试仓', 2125144737039409153, 'A区', 'MQTT', 'env-secret-0001', 0, '1.0.0', NOW(), 1, 0)
ON DUPLICATE KEY UPDATE device_name=VALUES(device_name);

INSERT INTO wms_alarm_rule (id, tenant_id, name, device_type, warehouse_id, area_id, metric, operator, threshold, duration_sec, level, dedup_minutes, notify_channels, enabled, create_time, logic_del, version)
VALUES (900000000000000201, 2125109264488890369, '冷链温度超8℃', 'ENV_SENSOR', 2125144735953084418, 2125144737039409153, 'temp', 'gt', 8.000, 600, 'P1', 5, 'station', 1, NOW(), 1, 0)
ON DUPLICATE KEY UPDATE name=VALUES(name);

INSERT INTO wms_alarm_rule (id, tenant_id, name, device_type, warehouse_id, area_id, metric, operator, threshold, duration_sec, level, dedup_minutes, notify_channels, enabled, create_time, logic_del, version)
VALUES (900000000000000202, 2125109264488890369, '设备离线', 'PDA', NULL, NULL, 'heartbeat', 'lt', 1.000, 90, 'P2', 30, 'station', 1, NOW(), 1, 0)
ON DUPLICATE KEY UPDATE name=VALUES(name);
