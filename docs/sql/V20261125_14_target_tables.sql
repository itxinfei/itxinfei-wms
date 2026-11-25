-- 08 目标表补齐：平台权限、字典、批次/条码、作业明细、任务日志、看板快照。
-- 可重复执行；不改动已有表，不删数据。

CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  code VARCHAR(64) NOT NULL COMMENT '角色编码',
  name VARCHAR(64) NOT NULL COMMENT '角色名称',
  remark VARCHAR(255) NULL COMMENT '备注',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '状态 1启用 0停用',
  create_user BIGINT NULL COMMENT '创建人',
  create_name VARCHAR(64) NULL COMMENT '创建人姓名',
  create_time DATETIME NULL COMMENT '创建时间',
  update_user BIGINT NULL COMMENT '修改人',
  update_name VARCHAR(64) NULL COMMENT '修改人姓名',
  update_time DATETIME NULL COMMENT '修改时间',
  logic_del TINYINT NOT NULL DEFAULT 1 COMMENT '逻辑删除 1正常 0删除',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_tenant_code (tenant_id, code),
  KEY idx_role_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='角色';

CREATE TABLE IF NOT EXISTS sys_permission (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL DEFAULT 0 COMMENT '租户ID，0表示平台公共权限',
  code VARCHAR(128) NOT NULL COMMENT '权限码，如 warehouse:add',
  name VARCHAR(64) NOT NULL COMMENT '权限名称',
  type VARCHAR(16) NOT NULL DEFAULT 'ACTION' COMMENT '类型 MENU/ACTION',
  path VARCHAR(255) NULL COMMENT '菜单路径',
  method VARCHAR(16) NULL COMMENT 'HTTP方法',
  parent_id BIGINT NULL COMMENT '父级ID',
  sort INT NOT NULL DEFAULT 0 COMMENT '排序',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '状态 1启用 0停用',
  create_user BIGINT NULL COMMENT '创建人',
  create_name VARCHAR(64) NULL COMMENT '创建人姓名',
  create_time DATETIME NULL COMMENT '创建时间',
  update_user BIGINT NULL COMMENT '修改人',
  update_name VARCHAR(64) NULL COMMENT '修改人姓名',
  update_time DATETIME NULL COMMENT '修改时间',
  logic_del TINYINT NOT NULL DEFAULT 1 COMMENT '逻辑删除 1正常 0删除',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (id),
  UNIQUE KEY uk_permission_tenant_code (tenant_id, code),
  KEY idx_permission_parent (tenant_id, parent_id, sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='权限码';

CREATE TABLE IF NOT EXISTS sys_user_role (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  role_id BIGINT NOT NULL COMMENT '角色ID',
  create_user BIGINT NULL COMMENT '创建人',
  create_name VARCHAR(64) NULL COMMENT '创建人姓名',
  create_time DATETIME NULL COMMENT '创建时间',
  update_user BIGINT NULL COMMENT '修改人',
  update_name VARCHAR(64) NULL COMMENT '修改人姓名',
  update_time DATETIME NULL COMMENT '修改时间',
  logic_del TINYINT NOT NULL DEFAULT 1 COMMENT '逻辑删除 1正常 0删除',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_role (tenant_id, user_id, role_id),
  KEY idx_user_role_role (tenant_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户角色';

CREATE TABLE IF NOT EXISTS sys_dict (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  code VARCHAR(64) NOT NULL COMMENT '字典编码',
  name VARCHAR(64) NOT NULL COMMENT '字典名称',
  remark VARCHAR(255) NULL COMMENT '备注',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '状态 1启用 0停用',
  create_user BIGINT NULL COMMENT '创建人',
  create_name VARCHAR(64) NULL COMMENT '创建人姓名',
  create_time DATETIME NULL COMMENT '创建时间',
  update_user BIGINT NULL COMMENT '修改人',
  update_name VARCHAR(64) NULL COMMENT '修改人姓名',
  update_time DATETIME NULL COMMENT '修改时间',
  logic_del TINYINT NOT NULL DEFAULT 1 COMMENT '逻辑删除 1正常 0删除',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (id),
  UNIQUE KEY uk_dict_tenant_code (tenant_id, code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='字典';

CREATE TABLE IF NOT EXISTS sys_dict_item (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  dict_code VARCHAR(64) NOT NULL COMMENT '字典编码',
  code VARCHAR(64) NOT NULL COMMENT '项编码',
  name VARCHAR(64) NOT NULL COMMENT '项名称',
  value VARCHAR(255) NULL COMMENT '项值',
  sort INT NOT NULL DEFAULT 0 COMMENT '排序',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '状态 1启用 0停用',
  create_user BIGINT NULL COMMENT '创建人',
  create_name VARCHAR(64) NULL COMMENT '创建人姓名',
  create_time DATETIME NULL COMMENT '创建时间',
  update_user BIGINT NULL COMMENT '修改人',
  update_name VARCHAR(64) NULL COMMENT '修改人姓名',
  update_time DATETIME NULL COMMENT '修改时间',
  logic_del TINYINT NOT NULL DEFAULT 1 COMMENT '逻辑删除 1正常 0删除',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (id),
  UNIQUE KEY uk_dict_item (tenant_id, dict_code, code),
  KEY idx_dict_item_sort (tenant_id, dict_code, sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='字典项';

CREATE TABLE IF NOT EXISTS wms_goods_barcode (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  goods_id BIGINT NOT NULL COMMENT '货品ID',
  barcode VARCHAR(128) NOT NULL COMMENT '条码',
  barcode_type VARCHAR(32) NULL COMMENT '条码类型 EAN13/CODE128/OTHER',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '状态 1启用 0停用',
  create_user BIGINT NULL COMMENT '创建人',
  create_name VARCHAR(64) NULL COMMENT '创建人姓名',
  create_time DATETIME NULL COMMENT '创建时间',
  update_user BIGINT NULL COMMENT '修改人',
  update_name VARCHAR(64) NULL COMMENT '修改人姓名',
  update_time DATETIME NULL COMMENT '修改时间',
  logic_del TINYINT NOT NULL DEFAULT 1 COMMENT '逻辑删除 1正常 0删除',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (id),
  UNIQUE KEY uk_barcode_tenant_code (tenant_id, barcode),
  KEY idx_barcode_goods (tenant_id, goods_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='货品条码';

CREATE TABLE IF NOT EXISTS wms_batch (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  batch_no VARCHAR(128) NOT NULL COMMENT '批次号',
  goods_id BIGINT NOT NULL COMMENT '货品ID',
  goods_code VARCHAR(64) NULL COMMENT '货品编码',
  goods_name VARCHAR(128) NULL COMMENT '货品名称',
  produce_date DATE NULL COMMENT '生产日期',
  expire_date DATE NULL COMMENT '到期日期',
  supplier VARCHAR(128) NULL COMMENT '供应商/来源',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '状态 1正常 0停用',
  remark VARCHAR(255) NULL COMMENT '备注',
  create_user BIGINT NULL COMMENT '创建人',
  create_name VARCHAR(64) NULL COMMENT '创建人姓名',
  create_time DATETIME NULL COMMENT '创建时间',
  update_user BIGINT NULL COMMENT '修改人',
  update_name VARCHAR(64) NULL COMMENT '修改人姓名',
  update_time DATETIME NULL COMMENT '修改时间',
  logic_del TINYINT NOT NULL DEFAULT 1 COMMENT '逻辑删除 1正常 0删除',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (id),
  UNIQUE KEY uk_batch_tenant_goods_batch (tenant_id, goods_id, batch_no),
  KEY idx_batch_expire (tenant_id, expire_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='批次主数据';

CREATE TABLE IF NOT EXISTS wms_receiving_list (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  receiving_id BIGINT NOT NULL COMMENT '收货任务ID',
  receipt_id BIGINT NOT NULL COMMENT '入库单ID',
  receipt_list_id BIGINT NULL COMMENT '入库明细ID',
  goods_id BIGINT NOT NULL COMMENT '货品ID',
  goods_code VARCHAR(64) NULL COMMENT '货品编码',
  goods_name VARCHAR(128) NULL COMMENT '货品名称',
  batch_no VARCHAR(128) NULL COMMENT '批次号',
  plan_num DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '计划数量',
  received_num DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '实收数量',
  damage_num DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '破损数量',
  produce_date DATE NULL COMMENT '生产日期',
  expire_date DATE NULL COMMENT '到期日期',
  create_user BIGINT NULL COMMENT '创建人',
  create_name VARCHAR(64) NULL COMMENT '创建人姓名',
  create_time DATETIME NULL COMMENT '创建时间',
  update_user BIGINT NULL COMMENT '修改人',
  update_name VARCHAR(64) NULL COMMENT '修改人姓名',
  update_time DATETIME NULL COMMENT '修改时间',
  logic_del TINYINT NOT NULL DEFAULT 1 COMMENT '逻辑删除 1正常 0删除',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (id),
  KEY idx_receiving_list_task (tenant_id, receiving_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='收货明细';

CREATE TABLE IF NOT EXISTS wms_grounding_list (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  grounding_id BIGINT NOT NULL COMMENT '上架任务ID',
  receipt_id BIGINT NOT NULL COMMENT '入库单ID',
  goods_id BIGINT NOT NULL COMMENT '货品ID',
  goods_code VARCHAR(64) NULL COMMENT '货品编码',
  goods_name VARCHAR(128) NULL COMMENT '货品名称',
  warehouse_id BIGINT NULL COMMENT '仓库ID',
  area_id BIGINT NULL COMMENT '库区ID',
  location_id BIGINT NULL COMMENT '库位ID',
  location_code VARCHAR(64) NULL COMMENT '库位编码',
  batch_no VARCHAR(128) NULL COMMENT '批次号',
  plan_num DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '计划上架数量',
  put_num DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '实际上架数量',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '状态 0待上架 1已上架',
  create_user BIGINT NULL COMMENT '创建人',
  create_name VARCHAR(64) NULL COMMENT '创建人姓名',
  create_time DATETIME NULL COMMENT '创建时间',
  update_user BIGINT NULL COMMENT '修改人',
  update_name VARCHAR(64) NULL COMMENT '修改人姓名',
  update_time DATETIME NULL COMMENT '修改时间',
  logic_del TINYINT NOT NULL DEFAULT 1 COMMENT '逻辑删除 1正常 0删除',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (id),
  KEY idx_grounding_list_task (tenant_id, grounding_id),
  KEY idx_grounding_list_location (tenant_id, location_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='上架明细';

CREATE TABLE IF NOT EXISTS wms_picking_list (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  picking_id BIGINT NOT NULL COMMENT '拣货任务ID',
  outbound_id BIGINT NOT NULL COMMENT '出库单ID',
  outbound_list_id BIGINT NULL COMMENT '出库明细ID',
  stock_id BIGINT NULL COMMENT '库存行ID',
  warehouse_id BIGINT NULL COMMENT '仓库ID',
  owner_id BIGINT NULL COMMENT '货主ID',
  location_id BIGINT NULL COMMENT '库位ID',
  location_code VARCHAR(64) NULL COMMENT '库位编码',
  goods_id BIGINT NOT NULL COMMENT '货品ID',
  goods_code VARCHAR(64) NULL COMMENT '货品编码',
  goods_name VARCHAR(128) NULL COMMENT '货品名称',
  batch_no VARCHAR(128) NULL COMMENT '批次号',
  alloc_qty DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '分配数量',
  picked_qty DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '实拣数量',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '状态 0待拣 1已拣',
  create_user BIGINT NULL COMMENT '创建人',
  create_name VARCHAR(64) NULL COMMENT '创建人姓名',
  create_time DATETIME NULL COMMENT '创建时间',
  update_user BIGINT NULL COMMENT '修改人',
  update_name VARCHAR(64) NULL COMMENT '修改人姓名',
  update_time DATETIME NULL COMMENT '修改时间',
  logic_del TINYINT NOT NULL DEFAULT 1 COMMENT '逻辑删除 1正常 0删除',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (id),
  KEY idx_picking_list_task (tenant_id, picking_id),
  KEY idx_picking_list_outbound (tenant_id, outbound_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='拣货分配明细';

CREATE TABLE IF NOT EXISTS wms_handover_list (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  handover_id BIGINT NOT NULL COMMENT '交接任务ID',
  outbound_id BIGINT NOT NULL COMMENT '出库单ID',
  outbound_list_id BIGINT NULL COMMENT '出库明细ID',
  goods_id BIGINT NOT NULL COMMENT '货品ID',
  goods_code VARCHAR(64) NULL COMMENT '货品编码',
  goods_name VARCHAR(128) NULL COMMENT '货品名称',
  batch_no VARCHAR(128) NULL COMMENT '批次号',
  plan_num DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '应交数量',
  real_num DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '实交数量',
  diff_num DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '差异数量',
  create_user BIGINT NULL COMMENT '创建人',
  create_name VARCHAR(64) NULL COMMENT '创建人姓名',
  create_time DATETIME NULL COMMENT '创建时间',
  update_user BIGINT NULL COMMENT '修改人',
  update_name VARCHAR(64) NULL COMMENT '修改人姓名',
  update_time DATETIME NULL COMMENT '修改时间',
  logic_del TINYINT NOT NULL DEFAULT 1 COMMENT '逻辑删除 1正常 0删除',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (id),
  KEY idx_handover_list_task (tenant_id, handover_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='交接明细';

CREATE TABLE IF NOT EXISTS wms_check_task_list (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  task_id BIGINT NOT NULL COMMENT '盘点任务ID',
  check_id BIGINT NOT NULL COMMENT '盘点单ID',
  stock_id BIGINT NULL COMMENT '库存行ID',
  warehouse_id BIGINT NULL COMMENT '仓库ID',
  area_id BIGINT NULL COMMENT '库区ID',
  location_id BIGINT NULL COMMENT '库位ID',
  location_code VARCHAR(64) NULL COMMENT '库位编码',
  goods_id BIGINT NOT NULL COMMENT '货品ID',
  goods_code VARCHAR(64) NULL COMMENT '货品编码',
  goods_name VARCHAR(128) NULL COMMENT '货品名称',
  batch_no VARCHAR(128) NULL COMMENT '批次号',
  book_qty DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '账面数量',
  actual_qty DECIMAL(18,3) NULL COMMENT '实盘数量',
  diff_qty DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '差异数量',
  create_user BIGINT NULL COMMENT '创建人',
  create_name VARCHAR(64) NULL COMMENT '创建人姓名',
  create_time DATETIME NULL COMMENT '创建时间',
  update_user BIGINT NULL COMMENT '修改人',
  update_name VARCHAR(64) NULL COMMENT '修改人姓名',
  update_time DATETIME NULL COMMENT '修改时间',
  logic_del TINYINT NOT NULL DEFAULT 1 COMMENT '逻辑删除 1正常 0删除',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (id),
  KEY idx_check_task_list_task (tenant_id, task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='盘点任务明细';

CREATE TABLE IF NOT EXISTS wms_increase_decrease_list (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  master_id BIGINT NOT NULL COMMENT '损益单ID',
  goods_id BIGINT NOT NULL COMMENT '货品ID',
  goods_code VARCHAR(64) NULL COMMENT '货品编码',
  goods_name VARCHAR(128) NULL COMMENT '货品名称',
  warehouse_id BIGINT NULL COMMENT '仓库ID',
  location_id BIGINT NULL COMMENT '库位ID',
  batch_no VARCHAR(128) NULL COMMENT '批次号',
  change_type VARCHAR(16) NOT NULL COMMENT '损益类型 INCREASE/DECREASE',
  qty DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '损益数量',
  create_user BIGINT NULL COMMENT '创建人',
  create_name VARCHAR(64) NULL COMMENT '创建人姓名',
  create_time DATETIME NULL COMMENT '创建时间',
  update_user BIGINT NULL COMMENT '修改人',
  update_name VARCHAR(64) NULL COMMENT '修改人姓名',
  update_time DATETIME NULL COMMENT '修改时间',
  logic_del TINYINT NOT NULL DEFAULT 1 COMMENT '逻辑删除 1正常 0删除',
  version INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本',
  PRIMARY KEY (id),
  KEY idx_incdec_list_master (tenant_id, master_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='损益明细';

CREATE TABLE IF NOT EXISTS wms_inbound_task_log (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  receipt_id BIGINT NOT NULL COMMENT '入库单ID',
  task_id BIGINT NULL COMMENT '任务ID',
  task_type VARCHAR(16) NOT NULL COMMENT '任务类型 RECEIVING/GROUNDING',
  action VARCHAR(32) NOT NULL COMMENT '动作 CREATE/START/COMPLETE/CANCEL/ADJUST',
  status TINYINT NULL COMMENT '动作后状态',
  operator_id BIGINT NULL COMMENT '操作人ID',
  operator_name VARCHAR(64) NULL COMMENT '操作人姓名',
  remark VARCHAR(255) NULL COMMENT '说明',
  create_time DATETIME NULL COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_inbound_log_receipt (tenant_id, receipt_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='入库任务日志';

CREATE TABLE IF NOT EXISTS ai_scene_log (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  user_id BIGINT NULL COMMENT '用户ID',
  scene VARCHAR(32) NOT NULL COMMENT '场景',
  question VARCHAR(1000) NULL COMMENT '问题',
  answer TEXT NULL COMMENT '回答',
  sources TEXT NULL COMMENT '引用来源',
  feedback TINYINT NULL COMMENT '反馈 1有用 0无用',
  feedback_text VARCHAR(255) NULL COMMENT '反馈说明',
  trace_id VARCHAR(64) NULL COMMENT '调用链路ID',
  create_time DATETIME NULL COMMENT '创建时间',
  update_time DATETIME NULL COMMENT '修改时间',
  PRIMARY KEY (id),
  KEY idx_ai_scene_tenant (tenant_id, scene, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='AI 场景与反馈';

CREATE TABLE IF NOT EXISTS wms_dashboard_snapshot (
  id BIGINT NOT NULL COMMENT '主键',
  tenant_id BIGINT NOT NULL COMMENT '租户ID',
  snapshot_date DATE NOT NULL COMMENT '快照日期',
  metric VARCHAR(64) NOT NULL COMMENT '指标编码',
  metric_name VARCHAR(64) NULL COMMENT '指标名称',
  value DECIMAL(18,3) NOT NULL DEFAULT 0 COMMENT '指标值',
  payload JSON NULL COMMENT '明细 JSON',
  create_time DATETIME NULL COMMENT '创建时间',
  update_time DATETIME NULL COMMENT '修改时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_dashboard_snapshot (tenant_id, snapshot_date, metric)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='看板快照';

-- 回填默认角色/权限元数据（只插不存在的业务键）
INSERT INTO sys_role (id, tenant_id, code, name, status, logic_del, version)
SELECT 1001 + t.id, t.id, 'ADMIN', '租户管理员', 1, 1, 0 FROM sys_tenant t
WHERE NOT EXISTS (SELECT 1 FROM sys_role r WHERE r.tenant_id=t.id AND r.code='ADMIN');
INSERT INTO sys_role (id, tenant_id, code, name, status, logic_del, version)
SELECT 1002 + t.id, t.id, 'STORE_MANAGER', '仓管员', 1, 1, 0 FROM sys_tenant t
WHERE NOT EXISTS (SELECT 1 FROM sys_role r WHERE r.tenant_id=t.id AND r.code='STORE_MANAGER');
INSERT INTO sys_role (id, tenant_id, code, name, status, logic_del, version)
SELECT 1003 + t.id, t.id, 'OPERATOR', '作业员', 1, 1, 0 FROM sys_tenant t
WHERE NOT EXISTS (SELECT 1 FROM sys_role r WHERE r.tenant_id=t.id AND r.code='OPERATOR');
INSERT INTO sys_role (id, tenant_id, code, name, status, logic_del, version)
SELECT 1004 + t.id, t.id, 'AUDITOR', '审核员', 1, 1, 0 FROM sys_tenant t
WHERE NOT EXISTS (SELECT 1 FROM sys_role r WHERE r.tenant_id=t.id AND r.code='AUDITOR');

INSERT INTO sys_user_role (id, tenant_id, user_id, role_id, logic_del, version)
SELECT 2001 + u.id, u.tenant_id, u.id, r.id, 1, 0 FROM sys_user u
JOIN sys_role r ON r.tenant_id=u.tenant_id AND r.code=u.role_code
WHERE NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.tenant_id=u.tenant_id AND ur.user_id=u.id AND ur.role_id=r.id);

INSERT INTO sys_permission (id, tenant_id, code, name, type, status, logic_del, version)
SELECT 3000 + rp.id, rp.tenant_id, rp.permission_code, rp.permission_code, 'ACTION', 1, 1, 0
FROM sys_role_permission rp
WHERE NOT EXISTS (
  SELECT 1 FROM sys_permission p WHERE p.tenant_id=rp.tenant_id AND p.code=rp.permission_code
);
