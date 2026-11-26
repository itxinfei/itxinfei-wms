-- 2026-11-26 测试库数据修复
-- 目标库 xfwms（192.168.20.88:3306），执行账号按环境变量配置，不在脚本中保存密码
--
-- 背景：
-- 1. 承运商 CA01「顺达物流」被软删（logic_del=0），列表为空。
-- 2. 仓库 WH-T1「测试仓」及其库区、库位已软删，但 wms_stock 仍有两条 144 件库存引用，
--    导致库存查询出现引用已删除仓库的孤儿数据。

-- 一、恢复承运商种子数据
UPDATE wms_carrier
SET logic_del = 1,
    update_time = NOW()
WHERE id = 2125144739149144065
  AND code = 'CA01'
  AND logic_del = 0;

-- 二、清理孤儿库存（软删，可通过将 logic_del 改回 1 恢复）
-- 注意：这两条库存属于已删除的测试仓，先在测试库确认 warehouse_id 仍不存在再执行。
UPDATE wms_stock
SET logic_del = 0,
    update_time = NOW()
WHERE id IN (900000000000000001, 900000000000000002)
  AND warehouse_id = 2125144735953084418
  AND logic_del = 1;

-- 校验
SELECT id, code, name, status, logic_del FROM wms_carrier WHERE code = 'CA01';
SELECT id, warehouse_id, warehouse_name, goods_code, total, logic_del
FROM wms_stock
WHERE warehouse_id = 2125144735953084418;
