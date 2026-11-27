![心飞 WMS](docs/brand/png/readme-banner-1600x600.png)

<div align="center">

**库存准、作业不断、每一步可追。**

多租户仓储执行系统 · 入库 / 上架 / 拣货 / 交接 / 盘点 / 库存 / PDA / AI / IOT

![Java 25](https://img.shields.io/badge/Java-25-2563eb?style=flat-square)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.3-2563eb?style=flat-square)
![Vue](https://img.shields.io/badge/Vue-3.5-2563eb?style=flat-square)
![MySQL](https://img.shields.io/badge/MySQL-8.4%20LTS-2563eb?style=flat-square)
![License](https://img.shields.io/badge/License-Apache--2.0-2563eb?style=flat-square)

</div>

**是什么：** 从单据到库存、从后台到 PDA、从权限到审计，一套能跑通的多租户 WMS。

## 60 秒看懂

| 你关心的 | 这套系统怎么处理 |
| --- | --- |
| 库存对不上 | 可用 / 冻结 / 待上架三口径；入库、上架、分配、交接、盘点、损益全记流水 |
| 高并发超卖 | CAS 条件更新 + 幂等键 + `X-Request-Id`；50 并发扣减实测 0 超卖 |
| 缺货就堵单 | 允许部分分配；缺货留记录，剩余继续执行；交接后才算出库完成 |
| 盘点走过场 | 任务、差异正负分色、复盘、转损益；差异不伪造为 0 |
| 多租户串数据 | `tenant_id` 行级隔离 + 后端 RBAC；越权 / 不存在统一 404 |
| 现场只用 PDA | uni-app H5/App；收货、上架、拣货、交接、盘点；离线队列 + 设备绑定 |

## 三条主线

```text
入库：入库单 → 收货任务 → 待上架 → 上架 → 可用库存
出库：出库单 → 库存分配 → 拣货 → 缺货 / 交接 → 出库完成
盘点：盘点单 → 盘点任务 → 差异 → 复盘 / 损益
```

每条线都有状态、任务和流水；异常有记录，不靠人脑补。

## 关键数字

| 指标 | 结果 |
| --- | --- |
| 10 万行分页 | **P95 103ms** |
| 50 并发扣减 | **0 超卖** |
| 管理端布局门禁 | **55/55 PASS** |
| AI 只读工具 | **12 个** |

<sub>数据来自仓库内压测脚本、测试记录与门禁报告，不是理论值。</sub>

## 为什么选它

| 差异点 | 做到什么 |
| --- | --- |
| 全链路闭环 | 入库、出库、盘点三条线都有状态、任务、流水；异常有记录 |
| 库存不超卖 | 三口径 + CAS + 幂等键；50 并发实测 0 超卖 |
| 缺货不堵单 | 部分分配、缺货留痕、剩余继续；交接后才完成 |
| 多租户不串数据 | 行级隔离 + 后端 RBAC + 统一 404 |
| PDA 能上现场 | 扫码、离线队列、设备绑定；收货到盘点全流程 |
| AI 只读可控 | 12 个只读工具；不碰写操作；默认关闭 |

**工程侧：** 10 万行分页 P95 103ms；布局门禁 55/55；依赖漏洞扫描退出码 0。

<details>
<summary>展开：23 项能力明细（业务 / 库存 / 权限 / 移动 / 工程）</summary>

### 业务链路

- **全链路闭环**：入库单 → 收货 → 待上架 → 上架 → 可用库存；出库单 → 分配 → 拣货 → 缺货 → 交接 → 出库完成；盘点 → 差异 → 复盘/损益。
- **收货按作业维度拆单**：按库区 + 货主 + 作业组拆任务，任务边界清晰。
- **上架有约束**：货主授权库位 + 容量/承重/体积/冷链校验 + 库位推荐；落库原子扣减容量。
- **缺货不堵单**：允许部分分配；缺货留记录，剩余继续执行；交接闭环后才算出库完成。
- **盘点可落地**：任务、差异正负分色、复盘、转损益；待盘点差异不伪造为 0。

### 库存与并发

- **库存三口径**：可用、冻结、待上架分开；收货先落待上架，上架后转可用；分配先冻结，交接后扣减。
- **流水只追加**：入库、上架、分配、拣货、交接、盘点、损益全记流水；来源单号、类型、操作人、时间可追。
- **并发不超卖**：状态推进用 CAS 条件更新 + 幂等键 + `X-Request-Id`；50 并发扣减实测不超卖。
- **单号统一**：`前缀 + yyyyMMdd + 4 位日流水`，入库、出库、任务、盘点同一套规则。

### 权限与多租户

- **行级隔离**：共享库 + `tenant_id`；`TenantContext` + MyBatis-Plus `TenantLineInnerInterceptor` 自动拼租户条件。
- **租户停用即拦截**：租户停用过滤器兜底，停用租户不能继续调业务接口。
- **后端真校验**：Sa-Token RBAC；菜单、路由、按钮按真实权限码过滤；动作码 `add/edit/del`。
- **越权不探测**：越权、无权限、资源不存在统一 HTTP 404；200 个不存在 id 实测全部 404。
- **审计可追溯**：审计表 append-only；`X-Request-Id` 贯穿请求；AI 调用、场景日志、慢 SQL、Actuator、MQTT 健康可查。

### 移动作业与智能

- **PDA 全流程**：uni-app H5/App；收货、上架、拣货、交接、盘点；扫码键盘模拟 800ms 识别。
- **设备绑定与离线**：未登记设备拒绝绑定；同设备后登录账号踢前一个；离线队列，离线进入只允许本机登录过的设备。
- **AI 只读可控**：12 个只读工具；权限码校验；最多 4 轮；Redis 保留 10 轮/30 分钟；库存版本缓存 5 分钟；默认 `ai.enabled=false`。
- **AI 不碰写操作**：只查数据、给建议；改单、改库存、删除一律拒绝并提示人工处理；数字必须来自本地工具查库。
- **IOT 可压测**：EMQX/MQTT + InfluxDB 时序 + 报警规则 + 报警记录；100 台设备 10 分钟压测跑过。

### 性能、UI 与工程

- **性能有数**：10 万行分页 P95 103ms；200 混合读写 P95 144ms；200 行详情 P95 65ms；首页四接口 P95 174ms。
- **UI 有门禁**：`DESIGN.md` 约束 token；1280/1366/1440/1920 + 125%/150% 缩放验收；布局门禁 55/55；新增裸样式和 `!important` 为 0。
- **工程模块化**：Maven 五模块；`8773 base` / `8774 biz` 可分开部署；springdoc 接口文档；依赖漏洞扫描退出码 0。
- **交付齐全**：Logo、图标、Banner、品牌板、分享图；数据库脚本、部署方案、需求收口、验收记录都在 `docs/`。

</details>

## 功能

| 模块 | 能力 |
| --- | --- |
| 基础资料 | 仓库、库区、库位、货品、货主、承运商、作业组 |
| 入库 | 入库单、收货任务、待上架库存、上架任务 |
| 出库 | 出库单、库存分配、拣货、缺货、交接 |
| 库存 | 可用/冻结/待上架、流水、损益、手工冻结 |
| 盘点 | 盘点单、任务、差异、复盘 |
| 系统与权限 | 租户、用户、角色、菜单、按钮权限、审计日志 |
| 设备与智能 | PDA、IOT 设备、MQTT、报警、AI 助手 |

## 界面

<table>
  <tr>
    <td width="50%"><img src="docs/images/screens/dashboard.png" alt="工作台"></td>
    <td width="50%"><img src="docs/images/screens/receipt.png" alt="入库单"></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/images/screens/outbound.png" alt="出库单"></td>
    <td width="50%"><img src="docs/images/screens/stock.png" alt="库存查询"></td>
  </tr>
</table>

<p align="center"><sub>工作台 · 入库单 · 出库单 · 库存查询</sub></p>

<div align="center">
<img src="docs/images/screens/pda-login.png" width="320" alt="PDA 登录">
</div>

<p align="center"><sub>PDA 登录 · 扫码作业入口</sub></p>

<sub>截图来自本地开发环境，使用测试数据。</sub>

## 架构

```text
管理端 Vue 3 ─┐
PDA uni-app ──┴─ /api ─┬─ base 8773   登录 / 租户 / 权限 / 主数据
                       └─ biz  8774   入库 / 出库 / 库存 / 盘点 / AI / IOT
                                      ├─ MySQL 8.4.13
                                      ├─ Redis 8.10.3
                                      ├─ EMQX 6.3 / MQTT
                                      └─ InfluxDB 3.12.1
```

两个后端服务可分开部署，前端按路径分流。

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

环境要求：JDK 25、Maven、Node.js、MySQL 8.4、Redis 8。

```bash
# 1. 初始化数据库：按文件名顺序执行 docs/sql/V*.sql
# 2. 首次安装公共模块
mvn -DskipTests install

# 3. 基础服务 8773
mvn -f wms-base-server/pom.xml spring-boot:run

# 4. 业务服务 8774
mvn -f wms-biz-server/pom.xml spring-boot:run

# 5. 管理端，默认 5173
cd wms-admin-vue
npm install
npm run dev

# 6. PDA H5
cd wms-pda
npm install
npm run dev:h5
```

开发环境：租户 `default`，账号 `admin`，密码 `123456`；生产环境必须更换。

## 文档

| 内容 | 路径 |
| --- | --- |
| 品牌资产与使用规则 | [`docs/brand`](docs/brand) |
| 中间件与数据部署 | [`docs/deployment/中间件与数据部署方案.md`](docs/deployment/中间件与数据部署方案.md) |
| 数据库脚本 | [`docs/sql`](docs/sql) |
| 需求与设计 | [`docs/requirements`](docs/requirements) |
| README 写法 | [`docs/README优化指南.md`](docs/README优化指南.md) |

## 边界

- AI 真实 Key 未配置，`ai.enabled=false`
- IOT MQTT 默认关闭，100 台设备压测为模拟数据
- 未做生产部署和长时间稳定性压测

## License

Apache-2.0，见 [LICENSE](LICENSE)。

仓库：[https://gitee.com/itxinfei/xfwms](https://gitee.com/itxinfei/xfwms)
