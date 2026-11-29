-- AI 链路厂商扩展：provider 存厂商预设 id，protocol 存实际接口协议。
-- protocol: openai=OpenAI Chat Completions；anthropic=Claude Messages；azure=Azure OpenAI api-key 头。
-- 测试环境密钥仍按明文保存，接口只回掩码；生产接 KMS/配置中心时替换 api_key 列。

SET @has_protocol := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'wms_ai_channel'
      AND COLUMN_NAME = 'protocol'
);
SET @ddl := IF(
    @has_protocol = 0,
    'ALTER TABLE `wms_ai_channel` ADD COLUMN `protocol` VARCHAR(32) NOT NULL DEFAULT ''openai'' COMMENT ''接口协议：openai/anthropic/azure'' AFTER `provider`',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

ALTER TABLE `wms_ai_channel`
    MODIFY COLUMN `provider` VARCHAR(32) NOT NULL DEFAULT 'custom'
        COMMENT '厂商预设 id：openai/anthropic/deepseek/openrouter/hcnsec/custom 等';
