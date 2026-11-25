-- 一品多码：条码字段扩容，支持英文逗号分隔的多个条码
ALTER TABLE wms_goods
    MODIFY COLUMN barcode VARCHAR(255) NULL COMMENT '条码，多个用英文逗号分隔';
