-- 03 出库明细批次要求：允许建单时指定批次，分配库存按批次过滤
ALTER TABLE wms_outbound_list
    ADD COLUMN batch_no VARCHAR(128) NULL COMMENT '批次要求，为空表示不限定' AFTER goods_name;
