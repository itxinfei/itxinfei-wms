-- 2026-11-26 第 1 批：库存人工冻结量
USE xfwms;

ALTER TABLE wms_stock
  ADD COLUMN manual_frozen DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '人工冻结数量' AFTER frozen;
