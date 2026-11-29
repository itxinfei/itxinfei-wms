-- AI 多链路配置：一条记录一个 OpenAI 兼容通道，priority 越小越先试。
-- 测试环境密钥按明文保存，接口只返回掩码；生产接 KMS/配置中心时替换 api_key 列。
CREATE TABLE IF NOT EXISTS `wms_ai_channel` (
    `id`                BIGINT       NOT NULL COMMENT '主键',
    `tenant_id`         BIGINT       NOT NULL COMMENT '租户',
    `name`              VARCHAR(64)  NOT NULL COMMENT '通道名称',
    `provider`          VARCHAR(32)  NOT NULL DEFAULT 'openai' COMMENT '协议标识：openai/ark/ollama/custom',
    `base_url`          VARCHAR(255) NOT NULL COMMENT 'OpenAI 兼容根地址，如 https://api.hcnsec.cn/v1',
    `api_key`           VARCHAR(1024) NOT NULL DEFAULT '' COMMENT 'API Key，接口不回传',
    `model`             VARCHAR(128) NOT NULL COMMENT '模型 ID',
    `priority`          INT          NOT NULL DEFAULT 10 COMMENT '优先级，越小越先试',
    `enabled`           TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    `timeout_seconds`   INT          NOT NULL DEFAULT 60 COMMENT '单次调用超时秒',
    `temperature`       DECIMAL(3,2) NOT NULL DEFAULT 0.20 COMMENT '温度',
    `remark`            VARCHAR(255) NULL COMMENT '备注',
    `last_status`       VARCHAR(16)  NOT NULL DEFAULT 'UNKNOWN' COMMENT 'UP/DOWN/UNKNOWN',
    `last_error`        VARCHAR(512) NULL COMMENT '最近一次错误，已脱敏',
    `last_checked_time` DATETIME     NULL COMMENT '最近检查时间',
    `create_user`       BIGINT       NULL,
    `create_name`       VARCHAR(64)  NULL,
    `create_time`       DATETIME     NULL,
    `update_user`       BIGINT       NULL,
    `update_name`       VARCHAR(64)  NULL,
    `update_time`       DATETIME     NULL,
    `logic_del`         TINYINT      NOT NULL DEFAULT 1 COMMENT '1有效 0删除',
    `version`           INT          NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_ai_channel_tenant` (`tenant_id`, `enabled`, `priority`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = 'AI 模型链路配置';
