<p align="center"><img src="docs/brand/banner.png" alt="心飞仓储 · ITXINFEI WMS" width="100%"/></p>

<h1 align="center">心飞仓储</h1>

<p align="center">
  <b>多租户仓储执行系统：入库 / 上架 / 拣货 / 交接 / 盘点 / 库存，PC 后台与 PDA 共用一套库存</b><br/>
  2 个可启动服务（base 8773 + biz 8774）+ 3 个公共模块，CAS 防超卖、批次效期可追溯、PDA 离线作业、AI 只读工具与 IoT 监控
</p>

<p align="center">
  <b>GitHub Pages</b>　
  <a href="https://itxinfei-wms.pages.dev/"><b>🌐 官网</b></a> ·
  <a href="https://itxinfei-wms.pages.dev/demo/admin/"><b>🖥 后台演示</b></a> ·
  <a href="https://itxinfei-wms.pages.dev/demo/pda/"><b>📟 PDA 手持端</b></a> ·
  <a href="https://itxinfei-wms.pages.dev/demo/screen/"><b>📊 库存看板</b></a>
</p>

<p align="center">
  <b>Cloudflare</b>　
  <a href="https://itxinfei-wms.pages.dev/"><b>🌐 官网</b></a> ·
  <a href="https://itxinfei-wms.pages.dev/demo/admin/"><b>🖥 后台演示</b></a> ·
  <a href="https://itxinfei-wms.pages.dev/demo/pda/"><b>📟 PDA 手持端</b></a> ·
  <a href="https://itxinfei-wms.pages.dev/demo/screen/"><b>📊 库存看板</b></a>
</p>

<p align="center">
  <a href="https://gitee.com/itxinfei/itxinfei-wms" target="_blank">Gitee</a> ·
  <a href="https://github.com/itxinfei/itxinfei-wms" target="_blank">GitHub</a> ·
  <a href="https://gitee.com/itxinfei/itxinfei-wms/releases">版本发布</a>
</p>

<p align="center">
  <a href="https://gitee.com/itxinfei/itxinfei-wms/stargazers"><img src="https://gitee.com/itxinfei/itxinfei-wms/badge/star.svg?theme=gvp" alt="star"></a>
  <a href="https://gitee.com/itxinfei/itxinfei-wms/members"><img src="https://gitee.com/itxinfei/itxinfei-wms/badge/fork.svg?theme=gvp" alt="fork"></a>
</p>

<p align="center">
  <img src="docs/badges/jdk.svg" alt="Java 25"/>
  <img src="docs/badges/spring-boot.svg" alt="Spring Boot 4.0.10"/>
  <img src="docs/badges/license.svg" alt="License Apache-2.0"/>
</p>

<p align="center"><b>简体中文</b> · <a href="README.en.md">English</a></p>

<p align="center"><sub>演示站为静态 mock 数据，不对接真实后端；入口访问码 <code>itxinfei</code>（Cloudflare 与 GitHub Pages 一致），演示账号 <code>admin / 123456</code> 已预填，各端登录页直接点「登录」即可。完整后端需按「启动」本地部署。GitHub Pages 为备用镜像。</sub></p>

---

**是什么：** 从单据到库存、从后台到 PDA、从权限到审计，一套已经在本地跑通真实接口的多租户 WMS。

> **⚠️ 先说清楚：克隆下来跑不起来是正常的**
>
> 本仓库只开放源码，不含建库脚本。数据库表结构与初始化数据随商业授权 / 私有化部署交付，克隆后启动连不上数据源属于预期现象，不是文件漏传。
>
> - **只想知道长什么样** → 点上面的演示地址，静态 mock 数据，不用装任何东西。
> - **要能真跑起来** → 拿预置虚拟机镜像（数据库、缓存、注册中心、消息队列全部配好，导入即用），或走私有化交付同时获取建库脚本。
> - **只想读代码、看架构** → 完全不受影响。
>
> 联系方式见文末。

## 60 秒看懂

| 你关心的 | 这套系统怎么处理 |
| --- | --- |
| 库存对不上 | 可用 / 冻结 / 待上架三口径；批次、效期、库存流水都能追到来源单号 |
| 高并发超卖 | CAS 条件更新 + 幂等键 + `X-Request-Id`；50 并发扣减实测 0 超卖 |
| 缺货就堵单 | 允许部分分配；缺货留记录，剩余继续执行；交接后才算出库完成 |
| 上架乱放 | 按仓库规则选库位：同货品合并 / 空库位 / 容量优先；再校验授权、容量、承重、体积和冷链 |
| 出库发错批次 | 分配策略按“货品类别 > 货主 > 默认 FEFO”生效；FIFO 按入库时间，FEFO 按效期 |
| 盘点走过场 | 任务、差异正负分色、复盘、转损益；差异不伪造为 0 |
| 多租户串数据 | `tenant_id` 行级隔离 + 后端 RBAC；越权 / 不存在统一 404 |
| 租户无限开号 | 用户、仓库新增前校验 `max_user`、`max_warehouse`；超限返回 6007 |
| 现场只用 PDA | uni-app H5/App；收货、上架、拣货、交接、盘点；离线队列 + 设备绑定 |

## 三条主线

```text
入库：入库单 → 收货任务 → 待上架 → 上架 → 可用库存
出库：出库单 → 库存分配 → 拣货 → 缺货 / 交接 → 出库完成
盘点：盘点单 → 盘点任务 → 差异 → 复盘 / 损益
```

入库、出库都有阶段计数、阶段条和下一步动作；取消只允许在还没产生实绩、还没开始拣货时执行。取消后库存回滚，流水留痕。

## 关键数字

| 指标 | 结果 |
| --- | --- |
| 10 万行分页 | **P95 103ms** |
| 50 并发扣减 | **0 超卖** |
| 管理端布局门禁 | **70/70 PASS**（14 条路由 × 5 个视口） |
| AI 只读工具 | **12 个** |

<sub>数据来自仓库内压测脚本、测试记录与门禁报告，不是理论值。</sub>

## 为什么选它

| 差异点 | 做到什么 |
| --- | --- |
| 全链路有状态 | 入库 1→2→4→5→6，出库分阶段；列表能筛，详情能看下一步，异常有记录 |
| 库存不超卖 | 三口径 + CAS + 幂等键；50 并发实测 0 超卖；取消出库能回滚冻结量 |
| 缺货不堵单 | 部分分配、缺货留痕、剩余继续；交接完成后才写出库完成 |
| 上架和分配都有规则 | 仓库级上架规则三选一；出库分配支持货主级、货品类别级 FIFO/FEFO |
| 多租户有硬边界 | 行级隔离 + 后端权限 + 统一 404；用户和仓库数量按套餐配额拦截 |
| 现场和智能不越权 | PDA 五流程离线可用；AI 只查不写，12 个工具都走权限校验 |

**工程侧：** 10 万行分页 P95 103ms；布局门禁 70/70；依赖漏洞扫描退出码 0。

<details>
<summary>展开：34 项能力明细（业务 / 库存 / 主数据 / 平台 / 移动与智能）</summary>

### 业务链路

- **单据阶段可查**：入库、出库列表有阶段计数和筛选，详情有阶段条；阶段动作和取消条件按后端状态校验。
- **收货按作业维度拆单**：按库区 + 货主 + 作业组拆任务；收货数量不能超过应收，超收直接拦截。
- **收货带上批次和效期**：批次号、生产日期、到期日随收货进待上架库存，上架后原样落到可用库存。
- **上架有约束**：只推荐货主已授权、库区启用、容量/承重/体积满足的库位；冷链货品只能进冷藏仓。
- **上架规则可配置**：仓库可选同货品合并优先、空库位优先、容量优先；推荐接口按规则排序，不用改代码。
- **出库分配分级**：货品类别策略高于货主策略，最后回落到 FEFO；同一单据按货品缓存策略，不重复查库。
- **缺货不堵单**：允许部分分配；缺货按货品汇总落 `wms_shortage`；剩余继续拣货和交接，交接完成后出库才结束。
- **单据能打印**：入库单、出库单在浏览器直接打 A4 或 A5，带单头、明细、合计、签字栏和打印时间；A5 会收紧字号和列宽。
- **条码标签能打印**：货品和库位可按 60×40、50×30、100×150 mm 打标签，支持 1–50 份、13 位数字优先 EAN13、其它走 CODE128。

### 库存

- **库存三口径**：可用、冻结、待上架分开；收货先落待上架，上架后转可用；分配先冻结，交接后扣减。
- **批次和效期可追**：库存按仓库 + 库区 + 库位 + 货主 + 货品 + 批次拆分；库存页能看批次、生产日期、到期日和临期/过期标签。
- **安全库存能落地**：货品维护安全库存；库存页汇总低于安全库存的货品，明细给安全库存、可用量和缺口。
- **库存范围能筛**：按仓库、货主筛选库存，范围标题和批次计数跟着变；批次计数拆到仓库 + 货主，不跨仓混算。
- **流水只追加**：入库、上架、分配、拣货、交接、盘点、损益、冻结、解冻都记流水；来源单号、类型、操作人、时间可查。
- **冻结和损益**：支持手工冻结/解冻；盘盈盘亏走损益单，审批后才调整库存。

### 主数据

- **仓库 / 库区 / 库位**：编码唯一、库区数量回写；库位按行列层坐标唯一，库位视图按坐标渲染。
- **仓库上架规则**：每个仓库单独配置 `MERGE` / `EMPTY` / `CAPACITY`，新增仓库默认 `MERGE`。
- **货品**：支持一品多码、条码租户内唯一、货品类别、安全库存、存储要求、保质期和启停。
- **货主**：维护货主编码、名称和出库分配策略（FIFO/FEFO）；货主授权库位决定可上架范围。
- **承运商和作业组**：承运商维护名称、联系人、电话；作业组参与收货拆单。

### 平台与安全

- **多租户隔离**：共享库 + `tenant_id`；`TenantContext` + MyBatis-Plus 租户拦截器自动拼条件。
- **租户配额**：新增用户/仓库前读 `max_user`、`max_warehouse`；`0` 或空表示不限，超限抛 6007。
- **权限真校验**：Sa-Token RBAC；菜单、路由、按钮按真实权限码过滤；越权、无权限、资源不存在统一 404。
- **登录和审计**：登录失败锁定；审计表只追加；`X-Request-Id` 贯穿请求，AI 调用、慢 SQL、MQTT 健康都能查。
- **并发和幂等**：单据状态推进用 CAS；提交类接口带幂等键，重复请求返回首次结果。
- **可观测和接口文档**：springdoc 在线接口文档、Actuator 健康检查、traceId、慢 SQL 日志。

### 移动与智能

- **PDA 五流程**：登录、收货、上架、拣货、交接、盘点都能在 uni-app H5/App 里走完。
- **设备绑定和离线**：未登记设备拒绝绑定；同设备后登录账号踢前一个；离线队列，断网时只允许本机登录过的设备。
- **扫码识别**：库位先按当前任务行匹配，货品按编码/条码匹配，再按 `LOC-/SKU-/WH-/AR-/RCPT-/OUT-/PCK-/CHK-` 提示码类型；不靠前缀硬猜，`PDA-LOC-*` 这类库位也能扫。
- **AI 只读可控**：12 个只读工具，全部走权限校验；Redis 保留 10 轮/30 分钟；库存版本缓存 5 分钟。
- **AI 不碰写操作**：只查数据、给建议；改单、改库存、删除一律拒绝并提示人工处理；数字必须来自本地工具查库。
- **AI 多链路**：后台可配厂商、协议、模型和主备通道；主通道失败按顺序切备用，配置页能拉模型列表。
- **IOT 监控**：EMQX/MQTT 接设备状态、遥测和报警；InfluxDB 存时序；报警有规则、记录、详情趋势和 P1 横幅。
- **工作台**：待办数量、库存汇总、P1 报警、阶段待办都能直接跳业务页。

</details>

## 功能

| 模块 | 已实现 |
| --- | --- |
| 基础资料 | 仓库、库区、库位、货品、货品类别、货主、承运商、作业组；仓库上架规则、货主分配策略、条码标签打印 |
| 入库 | 入库单、收货任务、待上架库存、上架任务、收货批次/效期、超收拦截、A4/A5 打印 |
| 出库 | 出库单、库存分配、部分缺货、拣货任务、交接任务、取消回滚、A4/A5 打印 |
| 库存 | 可用/冻结/待上架、批次效期、安全库存、临期/过期、范围筛选、库存流水、冻结/解冻、损益 |
| 盘点 | 盘点单、盘点任务、差异、复盘、转损益 |
| 系统与权限 | 租户配额、用户、角色、菜单、按钮权限、登录锁定、审计日志 |
| PDA | 登录、收货、上架、拣货、交接、盘点；扫码、设备绑定、离线队列 |
| AI | 12 个只读工具、权限校验、会话记忆、库存缓存、注入拒绝、多链路主备、链路配置页 |
| IOT | MQTT 接入、InfluxDB 时序、报警规则/记录、设备详情/趋势、报警导出 |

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
| 后端 | Java 25、Spring Boot 4.0.10、MyBatis-Plus 3.5.18.1、Sa-Token 1.46.0 |
| 数据 | MySQL 8.4.13 LTS、Redis 8.10.3 |
| IOT | EMQX 6.3.0、MQTT、InfluxDB 3.12.1 Core |
| 管理端 | Vue 3.5.46、TypeScript 6.0.3、Vite 8.4.1、Element Plus 2.14.9、Vue Router 5.6.0 |
| PDA | uni-app + Vue 3 + Vite 5 |
| 工程 | Maven 多模块，`8773 base` / `8774 biz` |

## 启动

环境要求：JDK 25、Maven、Node.js 24.16.0（见 `.nvmrc`）、MySQL 8.4.13、Redis 8.10.3。

```bash
# 1. 初始化数据库：本地 docs/sql 按文件名顺序执行 V*.sql（内部资料，不随仓库分发）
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

| 内容 | 位置 |
| --- | --- |
| 品牌资产与使用规则 | [`docs/brand`](docs/brand) |
| 界面截图与结构图 | [`docs/images`](docs/images) |
| 数据库脚本、部署方案、需求与验收记录 | 本地 `docs/` 保留，内部资料，不随仓库分发 |

- [中间件与数据部署方案.md](docs/deployment/中间件与数据部署方案.md)

## 上游来源与归属

本项目并非从零原创，包含源自以下公开项目的代码或设计元素（上游名称依据本地提交记录、包结构与代码特征核对）：

- **元蜂**：二次开发。该部分原始著作权归原作者所有，许可以其上游发布时附带的许可证为准（原始许可尚待核实，需人工确认后方可再许可）。

本仓 LICENSE 仅覆盖我方改写与新增的部分，不构成对上游代码的再许可。如需将上游部分用于闭源商用，请自行联系原作者取得授权；来源说明另见根目录 NOTICE。

## 边界

- AI 默认关闭，开启需配置外部模型 Key；仓库不提交真实 Key，真实模型效果还没做生产验证。
- IOT 只接 EMQX 模拟设备和压测数据，没接真实硬件；100 台设备 10 分钟是压测结果，不是现场规模。
- 打印已做入库单、出库单浏览器 A4/A5，以及 60×40、50×30、100×150 mm 条码标签；真实打印机、标签打印机和扫码枪识读还没现场验收。
- PDA 在 AVD 上跑通登录绑定、任务列表、盘点提交（账面 2 / 实盘 2，任务状态 2）和键盘模拟扫码，300 ms 延迟下列表仍能加载；摄像头自动扫码、扫码枪、离线队列 20 单和真机还没验。
- 租户配额锁是单实例 JVM 锁，多实例部署要换成数据库行锁或分布式锁。
- 没做生产部署和长时间稳定性压测，不能按生产可用宣传。

## 开源版与商业交付

> 本仓商业交付方案（模块划分、价格、工期、验收口径与常见问题）：[在线查看方案](docs/paid/商业交付方案-wms.md)　|　[下载 Word 版](docs/paid/商业交付方案-wms.docx)

本仓库以 Apache-2.0 开源，源码全给，可以自由改、自由商用，这部分不收费。

但「源码能跑」和「上线能用」中间隔着事，上一节边界写的就是这些：真实 PDA、扫码枪、标签打印机、真实 IoT 硬件、生产环境长期稳定性，我都没有现场验收过，也不会假装做过。

要的是上线可用，我提供商业交付：

| 项目 | 开源版（本仓库） | 商业交付 |
| --- | --- | --- |
| 部署 | 按「启动」自备 MySQL / Redis / Nacos / EMQX | 出容器编排，部署到你的服务器或内网，含域名、HTTPS、备份与恢复演练 |
| 硬件 | 浏览器打印模板 + AVD 上的 PDA 流程 | PDA 真机、扫码枪、标签打印机现场联调，60×40 / 50×30 / 100×150 mm 实物校验 |
| 业务改造 | 自己改 | 按你的入库单字段、库位规则、组织与权限重做，含联调与验收用例 |
| 多租户 | 单实例 JVM 配额锁 | 改数据库行锁或分布式锁，做多实例下的租户隔离验证 |
| 数据 | 演示假数据 | 商品 / 库位 / 期初库存导入与建账 |
| 后续 | 社区 issue | 交付后 12 个月缺陷修复与小需求迭代 |

三种常见合作方式：私有化部署（一次性）、按业务定制（按模块计价）、年度维护（按年）。

报价按模块算，不按仓库算；范围确认后出书面报价单。咨询请写明「WMS 商业咨询」，说清行业、单量量级和上线时间，我按这个给方案与报价。

## 联系

技术问题、bug 反馈、合作与闭源商用授权，都可以直接找我：

- 邮箱：[itxinfei@gmail.com](mailto:itxinfei@gmail.com)
- QQ：747011882 · QQ 群：[661543188](https://qm.qq.com/cgi-bin/qm/qr?k=gNgch-wCkfUu-QbI7DZSudrax2BN7vY0)
- 微信公众号：心飞为你飞 · 扫码关注
  <img src="wechat-qr.jpg" alt="心飞为你飞 公众号二维码" width="160">
- Gitee：[gitee.com/itxinfei](https://gitee.com/itxinfei) · GitHub：[github.com/itxinfei](https://github.com/itxinfei)

## License

Apache-2.0，见 [LICENSE](LICENSE)。

仓库：[https://gitee.com/itxinfei/itxinfei-wms](https://gitee.com/itxinfei/itxinfei-wms)
