-- 仓库级上架规则：MERGE 同货品合并优先、EMPTY 空库位优先、CAPACITY 容量优先。
-- 默认 MERGE，保持上线前“同货品合并、容量满足”的推荐顺序。

SET @has_putaway_strategy := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'wms_warehouse'
      AND COLUMN_NAME = 'putaway_strategy'
);
SET @ddl := IF(
    @has_putaway_strategy = 0,
    'ALTER TABLE `wms_warehouse` ADD COLUMN `putaway_strategy` VARCHAR(16) NOT NULL DEFAULT ''MERGE'' COMMENT ''上架规则 MERGE 同货品合并优先、EMPTY 空库位优先、CAPACITY 容量优先'' AFTER `included_num`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
