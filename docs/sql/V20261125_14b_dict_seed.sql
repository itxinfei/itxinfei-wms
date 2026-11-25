-- 2026-11-25 平台字典种子（幂等）
-- 覆盖 08 第五节要求的五类字典：单据状态、库位类型、货品温层、报警级别、损益类型。
-- 默认租户 2125109264488890369；新租户初始化时应按租户参数重放本脚本。

SET @tenant_id = 2125109264488890369;

INSERT INTO sys_dict (id, tenant_id, code, name, remark, status, create_user, create_name, create_time, logic_del, version) VALUES
(970000000000000001, @tenant_id, 'doc_status', '单据状态', '入库、出库、盘点单据状态', 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000000002, @tenant_id, 'location_type', '库位类型', '存储位、拣选位、暂存位、异常位', 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000000003, @tenant_id, 'goods_temp', '货品温层', '常温、冷藏、冷冻、恒温', 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000000004, @tenant_id, 'alarm_level', '报警级别', '提示、警告、严重、紧急', 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000000005, @tenant_id, 'loss_type', '损益类型', '盘盈、盘亏、报损、库存调整', 1, 2125109265281613826, 'admin', NOW(), 1, 0)
ON DUPLICATE KEY UPDATE name = VALUES(name), remark = VALUES(remark), status = VALUES(status), update_time = NOW();

INSERT INTO sys_dict_item (id, tenant_id, dict_code, code, name, value, sort, status, create_user, create_name, create_time, logic_del, version) VALUES
(970000000000001001, @tenant_id, 'doc_status', '1', '待提交', '1', 1, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000001002, @tenant_id, 'doc_status', '2', '待作业', '2', 2, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000001003, @tenant_id, 'doc_status', '3', '作业中', '3', 3, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000001004, @tenant_id, 'doc_status', '4', '待审核', '4', 4, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000001005, @tenant_id, 'doc_status', '5', '已完成', '5', 5, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000001006, @tenant_id, 'doc_status', '6', '已取消', '6', 6, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000002001, @tenant_id, 'location_type', '1', '存储位', 'STORAGE', 1, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000002002, @tenant_id, 'location_type', '2', '拣选位', 'PICKING', 2, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000002003, @tenant_id, 'location_type', '3', '暂存位', 'STAGING', 3, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000002004, @tenant_id, 'location_type', '4', '异常位', 'ABNORMAL', 4, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000003001, @tenant_id, 'goods_temp', '1', '常温', 'NORMAL', 1, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000003002, @tenant_id, 'goods_temp', '2', '冷藏', 'CHILLED', 2, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000003003, @tenant_id, 'goods_temp', '3', '冷冻', 'FROZEN', 3, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000003004, @tenant_id, 'goods_temp', '4', '恒温', 'CONSTANT', 4, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000004001, @tenant_id, 'alarm_level', '1', '提示', 'INFO', 1, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000004002, @tenant_id, 'alarm_level', '2', '警告', 'WARN', 2, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000004003, @tenant_id, 'alarm_level', '3', '严重', 'CRITICAL', 3, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000004004, @tenant_id, 'alarm_level', '4', '紧急', 'URGENT', 4, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000005001, @tenant_id, 'loss_type', '1', '盘盈', 'INCREASE', 1, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000005002, @tenant_id, 'loss_type', '2', '盘亏', 'DECREASE', 2, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000005003, @tenant_id, 'loss_type', '3', '报损', 'DAMAGE', 3, 1, 2125109265281613826, 'admin', NOW(), 1, 0),
(970000000000005004, @tenant_id, 'loss_type', '4', '库存调整', 'ADJUST', 4, 1, 2125109265281613826, 'admin', NOW(), 1, 0)
ON DUPLICATE KEY UPDATE name = VALUES(name), value = VALUES(value), sort = VALUES(sort), status = VALUES(status), update_time = NOW();
