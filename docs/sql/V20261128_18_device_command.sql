-- V20261128_18_device_command.sql
-- 设备指令下发审计：记录下发、跳过、发送失败与设备回执，不伪造 MQTT 状态

CREATE TABLE IF NOT EXISTS wms_device_command (
  id BIGINT NOT NULL PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  device_id BIGINT NOT NULL,
  device_code VARCHAR(64) NOT NULL,
  command VARCHAR(30) NOT NULL COMMENT 'restart/calibrate/config',
  payload VARCHAR(500) NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/SENT/ACKED/FAILED/SKIPPED',
  error_message VARCHAR(255) NULL,
  sent_time DATETIME NULL,
  ack_time DATETIME NULL,
  ack_payload VARCHAR(500) NULL,
  create_user BIGINT NULL,
  create_name VARCHAR(50) NULL,
  create_time DATETIME NULL,
  update_user BIGINT NULL,
  update_name VARCHAR(50) NULL,
  update_time DATETIME NULL,
  logic_del TINYINT NOT NULL DEFAULT 1,
  version INT NOT NULL DEFAULT 0,
  KEY idx_device_time (tenant_id, device_id, create_time),
  KEY idx_status_time (tenant_id, status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IOT 设备指令记录';
