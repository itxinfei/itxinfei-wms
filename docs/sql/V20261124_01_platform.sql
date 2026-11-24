-- ============================================================
-- xfwms M1 平台层建表脚本（V20261124_01）
-- 执行方式：mysql -uroot -p < V20261124_01_platform.sql
-- 说明：所有业务表统一含 tenant_id + 审计字段 + logic_del(1有效/0删除) + version
--       租户隔离由 MyBatis-Plus TenantLineInnerInterceptor 自动追加 tenant_id 条件
-- ============================================================

CREATE DATABASE IF NOT EXISTS `xfwms`
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `xfwms`;

-- ------------------------------------------------------------
-- 1. 租户（平台表，不参与租户过滤）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_tenant` (
  `id`             BIGINT       NOT NULL COMMENT '主键',
  `tenant_id`      BIGINT       DEFAULT NULL COMMENT '平台表固定 NULL',
  `code`           VARCHAR(50)  NOT NULL COMMENT '租户编码，登录时输入',
  `name`           VARCHAR(100) NOT NULL COMMENT '租户名称',
  `contact`        VARCHAR(50)  DEFAULT NULL COMMENT '联系人',
  `phone`          VARCHAR(20)  DEFAULT NULL COMMENT '联系电话',
  `status`         TINYINT      NOT NULL DEFAULT 1 COMMENT '0停用 1启用',
  `expire_time`    DATETIME     DEFAULT NULL COMMENT '到期时间，NULL 长期',
  `max_user`       INT          DEFAULT 20 COMMENT '最大用户数',
  `max_warehouse`  INT          DEFAULT 5  COMMENT '最大仓库数',
  `create_user`    BIGINT       DEFAULT NULL,
  `create_name`    VARCHAR(50)  DEFAULT NULL,
  `create_time`    DATETIME     DEFAULT NULL,
  `update_user`    BIGINT       DEFAULT NULL,
  `update_name`    VARCHAR(50)  DEFAULT NULL,
  `update_time`    DATETIME     DEFAULT NULL,
  `logic_del`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1有效 0删除',
  `version`        INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_code` (`code`)
) ENGINE = InnoDB COMMENT = '租户';

-- ------------------------------------------------------------
-- 2. 用户（M1 简化：role_code 直接挂在用户上，一人一角色）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_user` (
  `id`            BIGINT       NOT NULL COMMENT '主键',
  `tenant_id`     BIGINT       NOT NULL COMMENT '租户ID',
  `username`      VARCHAR(50)  NOT NULL COMMENT '登录名',
  `password`      VARCHAR(100) NOT NULL COMMENT 'BCrypt 密文',
  `name`          VARCHAR(50)  DEFAULT NULL COMMENT '姓名',
  `avatar`        VARCHAR(255) DEFAULT NULL COMMENT '头像',
  `introduction`  VARCHAR(255) DEFAULT NULL COMMENT '简介',
  `email`         VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  `role_code`     VARCHAR(50)  DEFAULT NULL COMMENT '角色编码，M1 一人一角色',
  `status`        TINYINT      NOT NULL DEFAULT 1 COMMENT '0停用 1启用',
  `create_user`   BIGINT       DEFAULT NULL,
  `create_name`   VARCHAR(50)  DEFAULT NULL,
  `create_time`   DATETIME     DEFAULT NULL,
  `update_user`   BIGINT       DEFAULT NULL,
  `update_name`   VARCHAR(50)  DEFAULT NULL,
  `update_time`   DATETIME     DEFAULT NULL,
  `logic_del`     TINYINT      NOT NULL DEFAULT 1 COMMENT '1有效 0删除',
  `version`       INT          NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_tenant_username` (`tenant_id`, `username`),
  KEY `idx_user_tenant_role` (`tenant_id`, `role_code`)
) ENGINE = InnoDB COMMENT = '用户';

-- ------------------------------------------------------------
-- 3. 角色权限（role_code -> permission_code，权限码用 sa-token 通配符规则）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_role_permission` (
  `id`               BIGINT      NOT NULL COMMENT '主键',
  `tenant_id`        BIGINT      NOT NULL COMMENT '租户ID',
  `role_code`        VARCHAR(50) NOT NULL COMMENT '角色编码',
  `permission_code`  VARCHAR(100) NOT NULL COMMENT '权限码，* 表示全部',
  `logic_del`        TINYINT     NOT NULL DEFAULT 1 COMMENT '1有效 0删除',
  `create_time`      DATETIME    DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rp_tenant_role_perm` (`tenant_id`, `role_code`, `permission_code`)
) ENGINE = InnoDB COMMENT = '角色权限';

-- ------------------------------------------------------------
-- 4. 仓库（业务表，租户隔离示例）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `wms_warehouse` (
  `id`            BIGINT        NOT NULL COMMENT '主键',
  `tenant_id`     BIGINT        NOT NULL COMMENT '租户ID',
  `code`          VARCHAR(50)   NOT NULL COMMENT '编码',
  `name`          VARCHAR(50)   NOT NULL COMMENT '名称',
  `type`          VARCHAR(10)   NOT NULL COMMENT '中转仓:ZZ 加工仓:JG 储备仓:CB 冷藏仓:LC',
  `location`      VARCHAR(100)  DEFAULT NULL COMMENT '省市区描述',
  `province`      VARCHAR(10)   NOT NULL COMMENT '省',
  `city`          VARCHAR(10)   NOT NULL COMMENT '市',
  `area`          VARCHAR(10)   NOT NULL COMMENT '区',
  `address`       VARCHAR(100)  DEFAULT NULL COMMENT '详细地址',
  `surface`       DECIMAL(12,2) DEFAULT NULL COMMENT '面积',
  `person_id`     BIGINT        DEFAULT NULL COMMENT '负责人ID',
  `person_name`   VARCHAR(10)   NOT NULL COMMENT '负责人姓名',
  `phone`         VARCHAR(20)   DEFAULT NULL COMMENT '联系电话',
  `included_num`  INT           DEFAULT 0 COMMENT '库区数量',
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
  UNIQUE KEY `uk_wh_tenant_code` (`tenant_id`, `code`),
  UNIQUE KEY `uk_wh_tenant_name` (`tenant_id`, `name`)
) ENGINE = InnoDB COMMENT = '仓库';

-- ============================================================
-- 种子数据：默认租户 + 管理员由 base-server 启动时 DevInitRunner 自动创建
-- （security.dev-init=true，密码 BCrypt 运行时生成，避免脚本内硬编码哈希）
-- ============================================================
