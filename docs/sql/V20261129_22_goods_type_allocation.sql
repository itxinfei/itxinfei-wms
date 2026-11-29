-- 货品类别级出库分配策略：FIFO/FEFO，空表示跟随货主策略。
-- 优先级：货品类别 > 货主 > 默认 FEFO。

SET @has_allocation_strategy := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'wms_goods_type'
      AND COLUMN_NAME = 'allocation_strategy'
);
SET @ddl := IF(
    @has_allocation_strategy = 0,
    'ALTER TABLE `wms_goods_type` ADD COLUMN `allocation_strategy` VARCHAR(16) NULL COMMENT ''出库分配策略 FIFO/FEFO，空表示跟随货主'' AFTER `name`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
