-- 2026-11-24 第二批：基础数据表（库区/库位/货品类型/货品/货主/承运商）
-- 库：xfwms  执行方式：mysql -uroot -p123456 -e "source docs/sql/V20261124_02_basedata.sql"

USE xfwms;

-- 库区
CREATE TABLE IF NOT EXISTS `wms_area` (
  `id`            BIGINT        NOT NULL COMMENT '主键',
  `tenant_id`     BIGINT        NOT NULL COMMENT '租户ID',
  `warehouse_id`  BIGINT        NOT NULL COMMENT '仓库ID',
  `code`          VARCHAR(50)   NOT NULL COMMENT '编码',
  `name`          VARCHAR(50)   NOT NULL COMMENT '名称',
  `surface`       DECIMAL(12,2) DEFAULT NULL COMMENT '面积',
  `purpose`       VARCHAR(50)   DEFAULT NULL COMMENT '用途',
  `included_num`  INT           NOT NULL DEFAULT 0 COMMENT '库位数量',
  `status`        TINYINT       NOT NULL DEFAULT 1 COMMENT '0停用 1启用',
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
  UNIQUE KEY `uk_area_tenant_code` (`tenant_id`, `code`),
  KEY `idx_area_tenant_wh` (`tenant_id`, `warehouse_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库区';

-- 库位
CREATE TABLE IF NOT EXISTS `wms_location` (
  `id`            BIGINT        NOT NULL COMMENT '主键',
  `tenant_id`     BIGINT        NOT NULL COMMENT '租户ID',
  `warehouse_id`  BIGINT        NOT NULL COMMENT '仓库ID',
  `area_id`       BIGINT        NOT NULL COMMENT '库区ID',
  `code`          VARCHAR(50)   NOT NULL COMMENT '编码',
  `name`          VARCHAR(50)   DEFAULT NULL COMMENT '名称',
  `row_no`        INT           NOT NULL DEFAULT 1 COMMENT '行',
  `col_no`        INT           NOT NULL DEFAULT 1 COMMENT '列',
  `layer_no`      INT           NOT NULL DEFAULT 1 COMMENT '层',
  `type`          VARCHAR(20)   NOT NULL DEFAULT 'STORAGE' COMMENT 'STORAGE存储 TEMP暂存 PICK拣选 EXCEPT异常',
  `max_volume`    DECIMAL(12,2) DEFAULT NULL COMMENT '容积',
  `max_weight`    DECIMAL(12,2) DEFAULT NULL COMMENT '承重',
  `max_num`       INT           DEFAULT NULL COMMENT '最大件数',
  `status`        TINYINT       NOT NULL DEFAULT 1 COMMENT '0禁用 1空闲 2占用 3锁定',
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
  UNIQUE KEY `uk_location_tenant_code` (`tenant_id`, `area_id`, `code`),
  UNIQUE KEY `uk_location_coord` (`tenant_id`, `area_id`, `row_no`, `col_no`, `layer_no`),
  KEY `idx_location_area` (`area_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库位';

-- 货品类型
CREATE TABLE IF NOT EXISTS `wms_goods_type` (
  `id`          BIGINT       NOT NULL COMMENT '主键',
  `tenant_id`   BIGINT       NOT NULL COMMENT '租户ID',
  `code`        VARCHAR(50)  NOT NULL COMMENT '编码',
  `name`        VARCHAR(50)  NOT NULL COMMENT '名称',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '0停用 1启用',
  `remark`      VARCHAR(255) DEFAULT NULL,
  `create_user` BIGINT       DEFAULT NULL,
  `create_name` VARCHAR(50)  DEFAULT NULL,
  `create_time` DATETIME     DEFAULT NULL,
  `update_user` BIGINT       DEFAULT NULL,
  `update_name` VARCHAR(50)  DEFAULT NULL,
  `update_time` DATETIME     DEFAULT NULL,
  `logic_del`   TINYINT      NOT NULL DEFAULT 1,
  `version`     INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_goods_type_code` (`tenant_id`, `code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='货品类型';

-- 货品
CREATE TABLE IF NOT EXISTS `wms_goods` (
  `id`              BIGINT        NOT NULL COMMENT '主键',
  `tenant_id`       BIGINT        NOT NULL COMMENT '租户ID',
  `code`            VARCHAR(50)   NOT NULL COMMENT '编码/SKU',
  `barcode`         VARCHAR(50)   DEFAULT NULL COMMENT '条码',
  `name`            VARCHAR(100)  NOT NULL COMMENT '名称',
  `type_id`         BIGINT        DEFAULT NULL COMMENT '货品类型ID',
  `spec`            VARCHAR(100)  DEFAULT NULL COMMENT '规格',
  `unit`            VARCHAR(20)   DEFAULT NULL COMMENT '单位',
  `volume`          DECIMAL(12,3) DEFAULT NULL COMMENT '体积(m³)',
  `weight`          DECIMAL(12,3) DEFAULT NULL COMMENT '重量(kg)',
  `shelf_life_days` INT           DEFAULT NULL COMMENT '保质期(天)',
  `storage_type`    VARCHAR(20)   DEFAULT NULL COMMENT 'NORMAL常温 COLD冷藏 FROZEN冷冻 DRY防潮',
  `status`          TINYINT       NOT NULL DEFAULT 1 COMMENT '0停用 1启用',
  `remark`          VARCHAR(255)  DEFAULT NULL,
  `create_user`     BIGINT        DEFAULT NULL,
  `create_name`     VARCHAR(50)   DEFAULT NULL,
  `create_time`     DATETIME      DEFAULT NULL,
  `update_user`     BIGINT        DEFAULT NULL,
  `update_name`     VARCHAR(50)   DEFAULT NULL,
  `update_time`     DATETIME      DEFAULT NULL,
  `logic_del`       TINYINT       NOT NULL DEFAULT 1,
  `version`         INT           NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_goods_code` (`tenant_id`, `code`),
  UNIQUE KEY `uk_goods_barcode` (`tenant_id`, `barcode`),
  KEY `idx_goods_type` (`type_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='货品';

-- 货主
CREATE TABLE IF NOT EXISTS `wms_owner` (
  `id`          BIGINT       NOT NULL COMMENT '主键',
  `tenant_id`   BIGINT       NOT NULL COMMENT '租户ID',
  `code`        VARCHAR(50)  NOT NULL COMMENT '编码',
  `name`        VARCHAR(100) NOT NULL COMMENT '名称',
  `person_name` VARCHAR(20)  DEFAULT NULL COMMENT '联系人',
  `phone`       VARCHAR(20)  DEFAULT NULL COMMENT '电话',
  `address`     VARCHAR(200) DEFAULT NULL COMMENT '地址',
  `settle_type` VARCHAR(20)  DEFAULT NULL COMMENT '结算方式',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '0停用 1启用',
  `remark`      VARCHAR(255) DEFAULT NULL,
  `create_user` BIGINT       DEFAULT NULL,
  `create_name` VARCHAR(50)  DEFAULT NULL,
  `create_time` DATETIME     DEFAULT NULL,
  `update_user` BIGINT       DEFAULT NULL,
  `update_name` VARCHAR(50)  DEFAULT NULL,
  `update_time` DATETIME     DEFAULT NULL,
  `logic_del`   TINYINT      NOT NULL DEFAULT 1,
  `version`     INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_owner_code` (`tenant_id`, `code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='货主';

-- 承运商
CREATE TABLE IF NOT EXISTS `wms_carrier` (
  `id`           BIGINT       NOT NULL COMMENT '主键',
  `tenant_id`    BIGINT       NOT NULL COMMENT '租户ID',
  `code`         VARCHAR(50)  NOT NULL COMMENT '编码',
  `name`         VARCHAR(100) NOT NULL COMMENT '名称',
  `person_name`  VARCHAR(20)  DEFAULT NULL COMMENT '联系人',
  `phone`        VARCHAR(20)  DEFAULT NULL COMMENT '电话',
  `carrier_type` VARCHAR(20)  DEFAULT NULL COMMENT '承运类型',
  `status`       TINYINT      NOT NULL DEFAULT 1 COMMENT '0停用 1启用',
  `remark`       VARCHAR(255) DEFAULT NULL,
  `create_user`  BIGINT       DEFAULT NULL,
  `create_name`  VARCHAR(50)  DEFAULT NULL,
  `create_time`  DATETIME     DEFAULT NULL,
  `update_user`  BIGINT       DEFAULT NULL,
  `update_name`  VARCHAR(50)  DEFAULT NULL,
  `update_time`  DATETIME     DEFAULT NULL,
  `logic_del`    TINYINT      NOT NULL DEFAULT 1,
  `version`      INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_carrier_code` (`tenant_id`, `code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='承运商';
