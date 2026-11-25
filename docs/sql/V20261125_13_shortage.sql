-- 2026-11-25 出库缺货记录：部分拣货时落库，供补发货跟踪
USE xfwms;

CREATE TABLE IF NOT EXISTS `wms_shortage` (
  `id` BIGINT NOT NULL COMMENT '主键',
  `tenant_id` BIGINT NOT NULL COMMENT '租户ID',
  `master_id` BIGINT NOT NULL COMMENT '出库单ID',
  `outbound_code` VARCHAR(50) DEFAULT NULL COMMENT '出库单号',
  `warehouse_id` BIGINT DEFAULT NULL COMMENT '仓库ID',
  `owner_id` BIGINT DEFAULT NULL COMMENT '货主ID',
  `goods_id` BIGINT NOT NULL COMMENT '货品ID',
  `goods_code` VARCHAR(50) DEFAULT NULL COMMENT '货品编码',
  `goods_name` VARCHAR(100) DEFAULT NULL COMMENT '货品名称',
  `plan_num` DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '应拣数量',
  `picked_num` DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '实拣数量',
  `shortage_num` DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '缺货数量',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '0待补发 1已补发 2已关闭',
  `remark` VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `create_user` BIGINT DEFAULT NULL,
  `create_name` VARCHAR(50) DEFAULT NULL,
  `create_time` DATETIME DEFAULT NULL,
  `update_user` BIGINT DEFAULT NULL,
  `update_name` VARCHAR(50) DEFAULT NULL,
  `update_time` DATETIME DEFAULT NULL,
  `logic_del` TINYINT NOT NULL DEFAULT 1 COMMENT '1有效 0删除',
  `version` INT NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_shortage_outbound_goods` (`tenant_id`,`master_id`,`goods_id`,`logic_del`),
  KEY `idx_shortage_status` (`tenant_id`,`status`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='拣货缺货记录';
