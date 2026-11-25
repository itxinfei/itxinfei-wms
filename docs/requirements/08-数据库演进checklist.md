# 08 数据库演进 checklist

> 现状只有 `docs/wms.sql` 里的 `wms_warehouse` 一张表，且没有租户字段。目标是把表补齐、把租户改造做干净。**每批 ≤10–15 张表**，一批一评审、一批一脚本，不一次性灌 40 张。

## 一、规范

| 项 | 约定 |
| --- | --- |
| 库名 | `xfwms`，`utf8mb4 / utf8mb4_general_ci`，MySQL 8.0 |
| 表前缀 | 平台：`sys_`；业务：`wms_`；物联：`iot_`；AI：`ai_` |
| 主键 | `id BIGINT`，由 `CodeWorker`/号段生成（`INPUT` 策略，不用自增，避免分库分表后冲突） |
| 公共字段 | `tenant_id`、`create_user`、`create_name`、`create_time`、`update_user`、`update_name`、`update_time`、`logic_del TINYINT DEFAULT 1`、`version INT DEFAULT 0` |
| 索引 | 主键之外，**所有索引前置 `tenant_id`**；唯一约束写成 `(tenant_id, 业务键)` |
| 金额/数量 | `DECIMAL(18,2)` / `DECIMAL(18,3)`，禁用 float/double |
| 时间 | `DATETIME`，应用侧统一 `Asia/Shanghai` |
| 枚举 | 用 `TINYINT` + 字典表，不用 varchar 存状态 |
| 注释 | 每列必须有 `COMMENT`，与实体字段 Javadoc 一致 |

## 二、目标表清单（按批次）

### 第 1 批：平台与权限（10 张）

`sys_tenant`、`sys_user`、`sys_role`、`sys_permission`、`sys_user_role`、`sys_role_permission`、`sys_dict`、`sys_dict_item`、`sys_oper_log`、`sys_login_log`

要点：`sys_permission` 存权限码 `code`（`warehouse:add`）+ 菜单路径 + 父级；`sys_user` 存 `tenant_id`、`password`(BCrypt)、`status`、`deleted`；日志表不参与租户插件（`sys_oper_log` 有 tenant_id 但按租户查询手工加，避免日志写入被插件拦截）。

### 第 2 批：基础数据（9 张）

`wms_warehouse`（改造）、`wms_area`、`wms_location`、`wms_goods`、`wms_goods_type`、`wms_goods_barcode`、`wms_owner`、`wms_owner_location`、`wms_carrier`

`wms_warehouse` 改造点（现有表）：
1. 加 `tenant_id BIGINT NOT NULL DEFAULT 1`。
2. 唯一键 `warehouse_code`、`warehouse_name` 改为 `uk_warehouse_code (tenant_id, code)`、`uk_warehouse_name (tenant_id, name)`。
3. 加 `version INT DEFAULT 0`。
4. 现有数据回填 `tenant_id=1`（默认租户）。
5. `included_num` 由库区维护回写，禁止前端改。

### 第 3 批：入库（8 张）

`wms_receipt`、`wms_receipt_list`、`wms_receiving`、`wms_receiving_list`、`wms_grounding`、`wms_grounding_list`、`wms_inbound_task_log`、`wms_batch`（批次主数据）

要点：主表存状态/计划/实绩汇总；明细表存 `goods_id`、计划量、实收量、批次、生产日期、破损数；`wms_batch` 统一批次维度（批次号 + 生产/到期日 + 货品），库存与流水都引用它。

### 第 4 批：出库（7 张）

`wms_outbound`、`wms_outbound_list`、`wms_picking`、`wms_picking_list`、`wms_handover`、`wms_handover_list`、`wms_shortage`

要点：`wms_picking_list` 记录分配时的 `batch_no`、`location_id`、`alloc_qty`、`pick_qty`；`wms_shortage` 只在部分拣货时落记录，供后续补发货。

### 第 5 批：盘点与库存（8 张）

`wms_check`、`wms_check_list`、`wms_check_task`、`wms_check_task_list`、`wms_increase_decrease`、`wms_increase_decrease_list`、`wms_stock`、`wms_stock_record`

要点：`wms_stock` 唯一键 `(tenant_id, warehouse_id, location_id, owner_id, goods_id, batch_no, status)`；`wms_stock_record` 只追加，按月分区（P2），`change_type` 走字典。

### 第 6 批：物联与 AI（7 张）

`wms_device`、`wms_alarm_rule`、`wms_alarm_record`、`iot_reject_log`、`ai_call_log`、`ai_scene_log`（场景与反馈）、`wms_dashboard_snapshot`（看板快照，缓存汇总数据）

要点：`wms_alarm_record` 存状态机（TRIGGERED/ACKED/RECOVERED/CLOSED）与去重键；`ai_call_log` 字段见 04，索引 `(tenant_id, create_time)`。

## 三、迁移 checklist（每批都走一遍）

- [ ] 1. 确认当前库已备份（`mysqldump` 产物 + 校验大小）。
- [ ] 2. 脚本命名 `V{日期}_{批次}_{描述}.sql`，放 `docs/sql/` 下，纳入版本管理。
- [ ] 3. 脚本可重复执行：`CREATE TABLE IF NOT EXISTS`、`ADD COLUMN IF NOT EXISTS`（MySQL 8 不支持则该句用条件判断脚本包一层）。
- [ ] 4. 先在 dev 库执行，再在 test 库执行，两次结果一致。
- [ ] 5. 执行后校验：表数、列注释、唯一键、`tenant_id` 是否存在、索引前缀是否合规（用 `information_schema` 出一份报告）。
- [ ] 6. 数据回填脚本单独执行，回填后抽样 10 条比对业务键。
- [ ] 7. 应用切到新库跑冒烟（登录 + 仓库列表 + 一张单据全流程）。
- [ ] 8. 记录到本文档「执行记录」表（批次、版本、执行人、时间、耗时、结果）。
- [ ] 9. 回滚预案：**新表直接 drop**；对已有表的加列不回滚（保留列，应用回退版本忽略它）；唯一键变更前必须备份原 DDL。

禁止事项：生产库直接 `ALTER` 改字段类型；在同一版本里既加列又删列；用 `TRUNCATE` 清业务表；跳过备份。

## 四、多租户改造 checklist（对每张业务表）

- [ ] `tenant_id BIGINT NOT NULL`（存量表先给默认值 1，再收紧非空）。
- [ ] 所有唯一键加 `tenant_id` 前缀，否则跨租户会撞唯一约束。
- [ ] 所有查询索引加 `tenant_id` 前缀（`(tenant_id, create_time)`、`(tenant_id, code)`）。
- [ ] 表登记到租户插件白名单 = 否（只有 4 张平台表在白名单）。
- [ ] 手写 XML SQL 检查：`where` 里是否漏租户条件（grep 全量 `select` 语句人工过一遍）。
- [ ] 数据初始化脚本按租户参数化（建租户时执行，不预置在全局脚本里）。
- [ ] 报表/导出 SQL 检查：是否跨租户 `group by`。

## 五、初始化数据（每个新租户）

1. 默认仓库（可选，租户创建时勾选「建默认仓」）。
2. 默认角色：仓管员、作业员、审核员、租户管理员，并绑定权限码。
3. 租户管理员账号（`sys_user`，password 由创建人设置或随机下发）。
4. 字典：单据状态、库位类型、货品温层、报警级别、损益类型。
5. 报警规则模板（冷链温度、设备离线两条默认规则，开关默认关）。

## 六、执行记录

| 日期 | 批次 | 版本 | 执行人 | 结果 |
| --- | --- | --- | --- | --- |
| 2026-11-24 | 第 1 批（平台与权限） | `V20261124_01_platform.sql` | itxinfei | 已执行：`xfwms` 库建 4 表（sys_tenant / sys_user / sys_role_permission / wms_warehouse），DevInitRunner 生成默认租户与 admin，`tenant_id` 写入正常 |
| 2026-11-24 | 第 2 批（基础数据） | `V20261124_02_basedata.sql` | itxinfei | 已执行：建 6 表（wms_area / wms_location / wms_goods_type / wms_goods / wms_owner / wms_carrier），均带 `tenant_id` + 审计列 + `logic_del/version`；唯一键全部 `tenant_id` 前缀。六组 CRUD 接口 curl 验证通过，仓库/库区的 `included_num` 汇总回写生效，测试数据已逻辑删除 |
| 2026-11-24 | 第 3 批（入库业务） | `V20261124_03_inbound.sql` | itxinfei | 已执行：建 4 表（wms_receipt / wms_receipt_list / wms_receiving / wms_grounding）。端到端跑通「建单→提交→分派→收货→完成收货→上架→完成上架」，状态 1→2→4→5→6，实收 10 = 计划 10；超收被拦截（code 400）；取消仅 1/2 状态可执行 |
| 2026-11-25 | 第 3–6 批（目标表补齐） | `V20261125_14_target_tables.sql` | itxinfei | 已执行：新增 16 表（sys_role / sys_permission / sys_user_role / sys_dict / sys_dict_item / wms_goods_barcode / wms_batch / wms_receiving_list / wms_grounding_list / wms_picking_list / wms_handover_list / wms_check_task_list / wms_increase_decrease_list / wms_inbound_task_log / ai_scene_log / wms_dashboard_snapshot），库内表数 35→51；脚本幂等，角色/权限种子按 `1001+tenant_id`、`3001+主键` 生成，重跑不重复 |
| 2026-11-25 | 性能索引 | `V20261125_14a_perf_indexes.sql` | itxinfei | 已执行：`wms_warehouse`、`wms_location`、`wms_receipt`、`wms_outbound` 增加 `(tenant_id, logic_del, create_time)` 联合索引；脚本用 information_schema 条件判断，可重复执行。10 万仓库、50 并发 200 请求分页 P95 由 2415ms 降至 174ms |
| 2026-11-25 | 字典种子 | `V20261125_14b_dict_seed.sql` | itxinfei | 已执行：5 类字典（单据状态 6 项、库位类型 4 项、货品温层 4 项、报警级别 4 项、损益类型 4 项）共 22 条字典项；`ON DUPLICATE KEY UPDATE` 幂等 |
