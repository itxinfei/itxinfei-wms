-- 2026-11-24 第三批：入库业务表（入库单/明细/收货任务/上架任务）
-- 库：xfwms  执行方式：mysql -uroot -p123456 -e "source docs/sql/V20261124_03_inbound.sql"

USE xfwms;

-- 入库单
CREATE TABLE IF NOT EXISTS `wms_receipt` (
  `id`               BIGINT        NOT NULL COMMENT '主键',
  `tenant_id`        BIGINT        NOT NULL COMMENT '租户ID',
  `code`             VARCHAR(50)   NOT NULL COMMENT '入库单号',
  `warehouse_id`     BIGINT        NOT NULL COMMENT '仓库ID',
  `owner_id`         BIGINT        NOT NULL COMMENT '货主ID',
  `type`             VARCHAR(20)   NOT NULL DEFAULT 'PURCHASE' COMMENT 'PURCHASE采购 RETURN退货 TRANSFER调拨 OTHER其他',
  `status`           TINYINT       NOT NULL DEFAULT 1 COMMENT '1新建 2收货中 3已取消 4收货完成 5上架中 6上架完成',
  `plan_arrive_time` DATETIME      DEFAULT NULL COMMENT '计划到货时间',
  `plan_num`         INT           NOT NULL DEFAULT 0 COMMENT '计划总数量',
  `received_num`     INT           NOT NULL DEFAULT 0 COMMENT '实收总数量',
  `cancel_reason`    VARCHAR(255)  DEFAULT NULL COMMENT '取消原因',
  `cancel_time`      DATETIME      DEFAULT NULL COMMENT '取消时间',
  `remark`           VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  `create_user`      BIGINT        DEFAULT NULL,
  `create_name`      VARCHAR(50)   DEFAULT NULL,
  `create_time`      DATETIME      DEFAULT NULL,
  `update_user`      BIGINT        DEFAULT NULL,
  `update_name`      VARCHAR(50)   DEFAULT NULL,
  `update_time`      DATETIME      DEFAULT NULL,
  `logic_del`        TINYINT       NOT NULL DEFAULT 1 COMMENT '1有效 0删除',
  `version`          INT           NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_receipt_tenant_code` (`tenant_id`, `code`),
  KEY `idx_receipt_wh_status` (`tenant_id`, `warehouse_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='入库单';

-- 入库单明细
CREATE TABLE IF NOT EXISTS `wms_receipt_list` (
  `id`            BIGINT        NOT NULL COMMENT '主键',
  `tenant_id`     BIGINT        NOT NULL COMMENT '租户ID',
  `master_id`     BIGINT        NOT NULL COMMENT '入库单ID',
  `goods_id`      BIGINT        NOT NULL COMMENT '货品ID',
  `goods_code`    VARCHAR(50)   DEFAULT NULL COMMENT '货品编码',
  `goods_name`    VARCHAR(100)  DEFAULT NULL COMMENT '货品名称',
  `plan_num`      INT           NOT NULL DEFAULT 0 COMMENT '计划数量',
  `received_num`  INT           NOT NULL DEFAULT 0 COMMENT '实收数量',
  `batch_no`      VARCHAR(50)   DEFAULT NULL COMMENT '批次号',
  `produce_date`  DATE          DEFAULT NULL COMMENT '生产日期',
  `expire_date`   DATE          DEFAULT NULL COMMENT '过期日期',
  `remark`        VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  `create_user`   BIGINT        DEFAULT NULL,
  `create_name`   VARCHAR(50)   DEFAULT NULL,
  `create_time`   DATETIME      DEFAULT NULL,
  `update_user`   BIGINT        DEFAULT NULL,
  `update_name`   VARCHAR(50)   DEFAULT NULL,
  `update_time`   DATETIME      DEFAULT NULL,
  `logic_del`     TINYINT       NOT NULL DEFAULT 1 COMMENT '1有效 0删除',
  `version`       INT           NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_receipt_list_master` (`master_id`),
  KEY `idx_receipt_list_goods` (`tenant_id`, `goods_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='入库单明细';

-- 收货任务
CREATE TABLE IF NOT EXISTS `wms_receiving` (
  `id`             BIGINT        NOT NULL COMMENT '主键',
  `tenant_id`      BIGINT        NOT NULL COMMENT '租户ID',
  `code`           VARCHAR(50)   NOT NULL COMMENT '任务号',
  `receipt_id`     BIGINT        NOT NULL COMMENT '入库单ID',
  `warehouse_id`   BIGINT        NOT NULL COMMENT '仓库ID',
  `area_id`        BIGINT        DEFAULT NULL COMMENT '作业库区ID',
  `operator_id`    BIGINT        DEFAULT NULL COMMENT '作业员ID',
  `operator_name`  VARCHAR(50)   DEFAULT NULL COMMENT '作业员',
  `plan_num`       INT           NOT NULL DEFAULT 0 COMMENT '计划数量',
  `received_num`   INT           NOT NULL DEFAULT 0 COMMENT '实收数量',
  `status`         TINYINT       NOT NULL DEFAULT 0 COMMENT '0待分配 1收货中 2收货完成 3已取消',
  `start_time`     DATETIME      DEFAULT NULL COMMENT '开始时间',
  `end_time`       DATETIME      DEFAULT NULL COMMENT '结束时间',
  `remark`         VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  `create_user`    BIGINT        DEFAULT NULL,
  `create_name`    VARCHAR(50)   DEFAULT NULL,
  `create_time`    DATETIME      DEFAULT NULL,
  `update_user`    BIGINT        DEFAULT NULL,
  `update_name`    VARCHAR(50)   DEFAULT NULL,
  `update_time`    DATETIME      DEFAULT NULL,
  `logic_del`      TINYINT       NOT NULL DEFAULT 1 COMMENT '1有效 0删除',
  `version`        INT           NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_receiving_tenant_code` (`tenant_id`, `code`),
  KEY `idx_receiving_receipt` (`receipt_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收货任务';

-- 上架任务
CREATE TABLE IF NOT EXISTS `wms_grounding` (
  `id`             BIGINT        NOT NULL COMMENT '主键',
  `tenant_id`      BIGINT        NOT NULL COMMENT '租户ID',
  `code`           VARCHAR(50)   NOT NULL COMMENT '任务号',
  `receipt_id`     BIGINT        NOT NULL COMMENT '入库单ID',
  `receiving_id`   BIGINT        DEFAULT NULL COMMENT '收货任务ID',
  `list_id`        BIGINT        DEFAULT NULL COMMENT '入库单明细ID',
  `goods_id`       BIGINT        NOT NULL COMMENT '货品ID',
  `goods_code`     VARCHAR(50)   DEFAULT NULL COMMENT '货品编码',
  `goods_name`     VARCHAR(100)  DEFAULT NULL COMMENT '货品名称',
  `batch_no`       VARCHAR(50)   DEFAULT NULL COMMENT '批次号',
  `area_id`        BIGINT        DEFAULT NULL COMMENT '库区ID',
  `location_id`    BIGINT        DEFAULT NULL COMMENT '库位ID',
  `plan_num`       INT           NOT NULL DEFAULT 0 COMMENT '待上架数量',
  `put_num`        INT           NOT NULL DEFAULT 0 COMMENT '已上架数量',
  `status`         TINYINT       NOT NULL DEFAULT 0 COMMENT '0待分配 1上架中 2上架完成 3已取消',
  `operator_id`    BIGINT        DEFAULT NULL COMMENT '作业员ID',
  `operator_name`  VARCHAR(50)   DEFAULT NULL COMMENT '作业员',
  `start_time`     DATETIME      DEFAULT NULL COMMENT '开始时间',
  `end_time`       DATETIME      DEFAULT NULL COMMENT '结束时间',
  `remark`         VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  `create_user`    BIGINT        DEFAULT NULL,
  `create_name`    VARCHAR(50)   DEFAULT NULL,
  `create_time`    DATETIME      DEFAULT NULL,
  `update_user`    BIGINT        DEFAULT NULL,
  `update_name`    VARCHAR(50)   DEFAULT NULL,
  `update_time`    DATETIME      DEFAULT NULL,
  `logic_del`      TINYINT       NOT NULL DEFAULT 1 COMMENT '1有效 0删除',
  `version`        INT           NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_grounding_tenant_code` (`tenant_id`, `code`),
  KEY `idx_grounding_receipt` (`receipt_id`),
  KEY `idx_grounding_location` (`tenant_id`, `location_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='上架任务';
