-- PDA 作业补字段：收货破损、交接车辆/实件数/差异原因、盘点差异说明
ALTER TABLE wms_receipt_list
    ADD COLUMN damaged_num INT NOT NULL DEFAULT 0 COMMENT '破损数量' AFTER received_num;

ALTER TABLE wms_handover
    ADD COLUMN vehicle_no VARCHAR(50) NULL COMMENT '车牌号' AFTER handover_name,
    ADD COLUMN actual_num INT NULL COMMENT '实交件数' AFTER vehicle_no,
    ADD COLUMN mismatch_reason VARCHAR(255) NULL COMMENT '件数不符原因' AFTER actual_num;

ALTER TABLE wms_check_list
    ADD COLUMN diff_reason VARCHAR(255) NULL COMMENT '差异说明' AFTER difference_num;
