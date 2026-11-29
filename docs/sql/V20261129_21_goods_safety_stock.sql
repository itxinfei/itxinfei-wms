-- 货品安全库存：用于全仓/筛选范围内的低库存预警，0 表示不参与预警。

SET @has_safety_stock := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'wms_goods'
      AND COLUMN_NAME = 'safety_stock'
);
SET @ddl := IF(
    @has_safety_stock = 0,
    'ALTER TABLE `wms_goods` ADD COLUMN `safety_stock` DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT ''安全库存'' AFTER `shelf_life_days`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE `wms_goods`
SET `safety_stock` = 0
WHERE `safety_stock` IS NULL;
