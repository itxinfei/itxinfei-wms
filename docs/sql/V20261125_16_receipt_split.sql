-- 03 收货任务拆分：明细挂库区/货主/作业组，并回写所属收货任务
ALTER TABLE wms_receipt_list
    ADD COLUMN area_id BIGINT NULL COMMENT '作业库区ID' AFTER master_id,
    ADD COLUMN owner_id BIGINT NULL COMMENT '货主ID' AFTER area_id,
    ADD COLUMN work_group VARCHAR(64) NULL COMMENT '作业组' AFTER owner_id,
    ADD COLUMN receiving_id BIGINT NULL COMMENT '所属收货任务ID' AFTER work_group;

ALTER TABLE wms_receipt_list
    ADD INDEX idx_receipt_list_receiving (receiving_id),
    ADD INDEX idx_receipt_list_area (area_id);

ALTER TABLE wms_receiving
    ADD COLUMN owner_id BIGINT NULL COMMENT '货主ID' AFTER area_id,
    ADD COLUMN work_group VARCHAR(64) NULL COMMENT '作业组' AFTER owner_id;

ALTER TABLE wms_receiving
    ADD INDEX idx_receiving_owner (owner_id);
