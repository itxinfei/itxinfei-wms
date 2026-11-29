-- 货主级出库分配策略：FEFO（效期优先，默认）/ FIFO（先进先出）。

SET @has_allocation_strategy := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'wms_owner'
      AND COLUMN_NAME = 'allocation_strategy'
);
SET @ddl := IF(
    @has_allocation_strategy = 0,
    'ALTER TABLE `wms_owner` ADD COLUMN `allocation_strategy` VARCHAR(16) NOT NULL DEFAULT ''FEFO'' COMMENT ''出库分配策略 FIFO/FEFO'' AFTER `settle_type`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE `wms_owner`
SET `allocation_strategy` = 'FEFO'
WHERE `allocation_strategy` IS NULL OR `allocation_strategy` NOT IN ('FIFO', 'FEFO');
