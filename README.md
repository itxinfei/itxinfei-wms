![心飞 WMS](docs/brand/png/readme-banner-1600x600.png)

# 心飞 WMS

**是什么：** 多租户仓储执行系统，覆盖入库、上架、出库、拣货、交接、盘点、库存、PDA、AI 只读工具和 IOT 设备监控。

![Java 25](https://img.shields.io/badge/Java-25-2563eb?style=flat-square)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.3-2563eb?style=flat-square)
![Vue](https://img.shields.io/badge/Vue-3.5-2563eb?style=flat-square)
![MySQL](https://img.shields.io/badge/MySQL-8.4%20LTS-2563eb?style=flat-square)
![License](https://img.shields.io/badge/License-Apache--2.0-2563eb?style=flat-square)

## 优势亮点

| 维度 | 亮点 | 具体表现 |
| --- | --- | --- |
| 业务链路 | 全链路闭环 | 入库单 → 收货 → 待上架 → 上架 → 可用库存；出库单 → 分配 → 拣货 → 缺货 → 交接 → 出库完成；盘点 → 差异 → 复盘/损益 |
| 入库 | 按作业维度拆单 | 收货任务按库区 + 货主 + 作业组拆分，任务边界清晰，不把整仓收货压给一个人 |
| 上架 | 有约束的推荐 | 货主授权库位 + 容量/承重/体积/冷链校验 + 库位推荐；上架落库原子扣减库位容量 |
| 出库 | 缺货不堵单 | 允许部分分配；拣货缺货留记录，剩余继续执行；交接闭环后才算出库完成 |
| 盘点 | 差异可落地 | 盘点任务、差异正负分色、复盘、转损益；待盘点差异不伪造为 0 |
| 库存 | 三口径分账 | 可用、冻结、待上架分开；收货先落待上架，上架后转可用；分配先冻结，交接后扣减 |
| 库存流水 | 只追加不修改 | 入库、上架、分配、拣货、交接、盘点、损益全记流水；来源单号、来源类型、操作人、时间可追 |
| 并发与幂等 | 不超卖、不重复执行 | 状态推进用 CAS 条件更新 + 幂等键 + `X-Request-Id`；50 并发扣减实测不超卖 |
| 单号 | 规则统一 | `前缀 + yyyyMMdd + 4 位日流水`，入库、出库、任务、盘点同一套规则 |
| 多租户 | 行级隔离 | 共享库 + `tenant_id`；`TenantContext` + MyBatis-Plus `TenantLineInnerInterceptor` 自动拼租户条件 |
| 租户生命周期 | 停用即拦截 | 租户停用过滤器兜底，停用租户不能继续调业务接口 |
| 权限 | 后端真校验 | Sa-Token RBAC；菜单、路由、按钮按真实权限码过滤；动作码 `add/edit/del` |
| 越权 | 不暴露资源存在性 | 越权、无权限、资源不存在统一 HTTP 404；200 个不存在 id 实测全部 404 |
| 审计 | 可追溯 | 审计表 append-only；`X-Request-Id` 贯穿请求；AI 调用、场景日志、慢 SQL、Actuator、MQTT 健康可查 |
| PDA | 移动作业全流程 | uni-app H5/App；收货、上架、拣货、交接、盘点；扫码键盘模拟 800ms 识别 |
| PDA 设备 | 绑定与离线 | 未登记设备拒绝绑定；同设备后登录账号踢掉前一个；离线队列，离线进入只允许本机登录过的设备 |
| AI | 只读、可控、可审计 | 12 个只读工具；权限码校验；最多 4 轮；会话 Redis 保留 10 轮/30 分钟；库存版本缓存 5 分钟；默认 `ai.enabled=false` |
| AI 边界 | 不碰写操作 | 只查数据、给建议；改单、改库存、删除一律拒绝并提示人工处理；数字必须来自本地工具查库 |
| IOT | 设备接入与报警 | EMQX/MQTT Topic + InfluxDB 时序 + 报警规则 + 报警记录；100 台设备 10 分钟压测跑过 |
| 性能 | 有实测数据 | 10 万行分页 P95 103ms；200 混合读写 P95 144ms；200 行详情 P95 65ms；首页四接口 P95 174ms |
| UI | 有规范、有门禁 | `DESIGN.md` 约束 token；1280/1366/1440/1920 + 125%/150% 缩放验收；布局门禁 55/55；新增裸样式和 `!important` 为 0 |
| 工程 | 模块化、双进程 | Maven 五模块；`8773 base` / `8774 biz` 可分开部署；接口文档 springdoc；依赖漏洞扫描退出码 0 |
| 交付 | 资产和文档齐全 | Logo、图标、Banner、品牌板、分享图；数据库脚本、部署方案、需求收口、验收记录都在 `docs/` |

## 功能

| 模块 | 内容 |
| --- | --- |
| 基础资料 | 仓库、库区、库位、货品、货主、承运商、作业组 |
| 入库 | 入库单、收货任务、待上架库存、上架任务 |
| 出库 | 出库单、库存分配、拣货、缺货、交接 |
| 库存 | 可用/冻结/待上架、流水、损益、手工冻结 |
| 盘点 | 盘点单、任务、差异、复盘 |
| 设备与智能 | PDA、IOT 设备、MQTT、报警、AI 助手 |

![工作台](docs/images/screens/dashboard.png)

<img src="docs/images/screens/pda-login.png" width="320" alt="PDA 登录">

## 技术栈

| 层 | 选型 |
| --- | --- |
| 后端 | Java 25、Spring Boot 4.1.3、MyBatis-Plus 3.5.18.1、Sa-Token 1.46.0 |
| 数据 | MySQL 8.4.13 LTS、Redis 8.10.3 |
| IOT | EMQX 6.3.0、MQTT、InfluxDB 3.12.1 Core |
| 管理端 | Vue 3.5.24、TypeScript 5.9.3、Vite 7.2.2、Element Plus 2.11 |
| PDA | uni-app + Vue 3 + Vite 5 |
| 工程 | Maven 多模块，`8773 base` / `8774 biz` |

## 启动

```bash
# 基础服务 8773
mvn -pl wms-base-server -am spring-boot:run

# 业务服务 8774
mvn -pl wms-biz-server -am spring-boot:run

# 管理端
cd wms-admin-vue
npm install
npm run dev

# PDA H5
cd wms-pda
npm install
npm run dev:h5
```

开发环境：租户 `default`，账号 `admin`，密码 `123456`。

数据库脚本在 `docs/sql/`，部署说明见 [`docs/deployment/中间件与数据部署方案.md`](docs/deployment/中间件与数据部署方案.md)。

## 品牌资产

完整 Logo、图标、Banner、品牌板、分享图在 [`docs/brand`](docs/brand)：

- 11 个 SVG 源文件
- 94 个 PNG
- 28 个站点图标文件（27 个 PNG + 多尺寸 ICO）
- 1600×600 Banner、1600×1200 品牌板、1200×630 分享图

## 验证

- 管理端 `npm run build` 通过
- `npm run ui:check` PASS
- `npm run ui:layout` 55/55 PASS
- PDA `npm run build:h5` 通过
- OWASP dependency-check 退出码 0

## 边界

- AI 真实 Key 未配置，`ai.enabled=false`
- IOT MQTT 默认关闭，100 台设备压测为模拟数据
- 未做生产部署和长时间稳定性压测

## License

Apache-2.0，见 [LICENSE](LICENSE)。

仓库：[https://gitee.com/itxinfei/xfwms](https://gitee.com/itxinfei/xfwms)
