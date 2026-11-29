-- 库存效期贯通：库存行直接带生产/过期日期，拣货按效期升序（空值最后）。
-- 历史库存从 wms_batch 回填，批次主数据仍是效期的来源。

SET @has_produce_date := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'wms_stock'
      AND COLUMN_NAME = 'produce_date'
);
SET @ddl := IF(
    @has_produce_date = 0,
    'ALTER TABLE `wms_stock` ADD COLUMN `produce_date` DATE NULL COMMENT ''生产日期'' AFTER `batch_no`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_expire_date := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'wms_stock'
      AND COLUMN_NAME = 'expire_date'
);
SET @ddl := IF(
    @has_expire_date = 0,
    'ALTER TABLE `wms_stock` ADD COLUMN `expire_date` DATE NULL COMMENT ''过期日期'' AFTER `produce_date`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_expire_index := (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'wms_stock'
      AND INDEX_NAME = 'idx_stock_expire'
);
SET @ddl := IF(
    @has_expire_index = 0,
    'CREATE INDEX `idx_stock_expire` ON `wms_stock` (`tenant_id`, `warehouse_id`, `owner_id`, `goods_id`, `status`, `expire_date`)',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE `wms_stock` s
JOIN `wms_batch` b
  ON b.tenant_id = s.tenant_id
 AND b.goods_id = s.goods_id
 AND b.batch_no = s.batch_no COLLATE utf8mb4_general_ci
 AND b.logic_del = 1
SET s.produce_date = COALESCE(s.produce_date, b.produce_date),
    s.expire_date = COALESCE(s.expire_date, b.expire_date)
WHERE s.batch_no <> ''
  AND s.logic_del = 1
  AND (s.produce_date IS NULL OR s.expire_date IS NULL);
