-- 盘点库位级锁定：独立锁表，不混用 wms_location.status（占用/锁定/禁用语义互斥，状态字段无法同时表达）
CREATE TABLE IF NOT EXISTS wms_location_lock (
  id BIGINT NOT NULL PRIMARY KEY,
  tenant_id BIGINT NOT NULL,
  warehouse_id BIGINT NULL,
  location_id BIGINT NOT NULL,
  location_code VARCHAR(50) NULL,
  check_id BIGINT NOT NULL,
  check_code VARCHAR(50) NULL,
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1 锁定 / 0 已释放',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  release_time DATETIME NULL,
  logic_del TINYINT NOT NULL DEFAULT 1,
  version INT NOT NULL DEFAULT 0,
  UNIQUE KEY uk_location_check (tenant_id, location_id, check_id),
  KEY idx_location_active (tenant_id, location_id, status, logic_del),
  KEY idx_check (tenant_id, check_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='盘点库位锁';
