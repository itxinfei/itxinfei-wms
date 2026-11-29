# xfwms 需求文档（v0.1）

> 2026-11-24 · 本目录是 xfwms 的自有需求基线，和 `docs/概要设计说明书.doc`（原元蜂WMS 资料）不是一套东西，后者只作业务参考，不再作为本项目的实施依据。

**一句话**：把黑马元蜂WMS 的壳改造成一套自有 WMS——认证从 pd-tools 换成 sa-token，Nacos 推迟到部署阶段再装，补上多租户、AI 智能体、IOT（MQTT + InfluxDB）和 PDA 端，先把「登录 → 仓库/库区/库位 → 入库 → 出库 → 盘点」这条主链路跑通。

## 一、现状基线（本轮实地勘察结论，不是推测）

| 部位 | 实况 |
| --- | --- |
| 前端 `wms-admin-vue` | Vue2 + TS + Element UI（vue-element-admin 改造）。101 个 `.vue`，基础信息／商务／库内／入库／出库 5 个模块 UI 齐全，`module-*/api` 下 25 个接口文件已写完 |
| 前端登录 | 假登录。`store/modules/user.ts` 里硬编码一枚 JWT，`Login()` 不调后端，`GetUserInfo()` 调 `/users/info` 但后端没有这个接口 |
| 后端 | 5 个 Maven 模块，Spring Boot 2.2.2 + Spring Cloud Hoxton + Nacos + Undertow。实际只有 `GET /warehouse/page`、`POST /warehouse` 两条接口，`wms-biz-server` 一个 Controller 都没有 |
| 依赖 | `com.itxinfei:pd-tools-*` 全部来自 `http://repo.itheima.net`，该地址现在 502，本机 `.m2` 无缓存 → `mvn` 必挂 |
| 运行环境 | JDK 25.0.3 / Maven 3.9.16 / Node 22.23.2；pom 里 `java.version=1.8`、Spring Boot 2.2.2 |
| 数据库 | `docs/wms.sql` 只有 `wms_warehouse` 一张表，其余全缺 |
| 接口契约 | 前端已按 `/area`、`/location`、`/goods`、`/goodsType`、`/owner`、`/carrier`、`/receipt`、`/receiving`、`/grounding`、`/outbound`、`/picking`、`/handover`、`/check`、`/checkTask`、`/increaseDecrease`、`/stock`、`/stockRecord`、`/home` 这些前缀写好请求，后端需要按这份契约补齐 |

## 二、文档索引

| 文档 | 内容 | 主要读者 |
| --- | --- | --- |
| [01-技术架构基线.md](01-技术架构基线.md) | Spring Boot 4.0.10 / JDK 25 改造、pd-tools 逐项替代方案、模块与包结构、统一响应与分页约定、本地配置方案 | 后端 |
| [02-认证授权与多租户.md](02-认证授权与多租户.md) | sa-token 落地参数、登录契约、RBAC 模型、tenant_id 行级隔离、前端登录改造要求 | 后端 / 前端 |
| [03-仓储业务需求.md](03-仓储业务需求.md) | 基础数据、入库、出库、盘点损益、实时库存、看板；状态机、业务规则、接口契约总表 | 全员 |
| [04-AI智能体需求.md](04-AI智能体需求.md) | Spring AI 接入、5 个场景、工具（Function Calling）清单、租户隔离与成本控制、验收指标 | 后端 |
| [05-IOT与物联网监控.md](05-IOT与物联网监控.md) | EMQX／MQTT Topic 与报文规范、InfluxDB 存储模型、报警引擎、设备页与监控大屏 | 后端 / 前端 |
| [06-PDA端需求.md](06-PDA端需求.md) | uni-app 选型、扫码协议、离线队列、收货/上架/拣货/交接/盘点页面清单 | 前端 |
| [07-非功能需求与验收.md](07-非功能需求与验收.md) | 性能容量、安全、可观测、兼容性、DoD 验收清单 | 全员 |
| [08-数据库演进checklist.md](08-数据库演进checklist.md) | 目标表清单、分批迁移步骤、租户改造 checklist、回滚 | 后端 |
| [09-M1改造记录.md](09-M1改造记录.md) | M1 实际改动清单、编译/启动/联调结果、中间件版本问题与待办 | 全员 |
| [10-前端Vue3迁移方案.md](10-前端Vue3迁移方案.md) | Vue2→Vue3 原地升级：构建链、核心层、新 UI 基线、批次计划、清理清单 | 前端 |
| [11-M2落地记录.md](11-M2落地记录.md) | M2 出库/库存/盘点损益全链路改动与真实接口验证 | 全员 |
| [12-M3M4落地记录.md](12-M3M4落地记录.md) | M3/M4：PDA、IOT/MQTT/Influx、AI 降级、权限/审计/traceId、跨行拆分与验收证据 | 全员 |
| [13-权限与可观测收尾记录.md](13-权限与可观测收尾记录.md) | 前端按真实权限过滤菜单/路由、404 兜底、MQTT 健康、慢 SQL、actuator info、权限码对齐与单测 | 全员 |
| [14-并发与IOT压测验收记录.md](14-并发与IOT压测验收记录.md) | 单号并发撞号修复、50 并发不超卖、200 并发混合读写、IDOR 200 次、100 台设备 10 分钟 MQTT 压测 | 全员 |
| [15-20261125需求收口记录.md](15-20261125需求收口记录.md) | 本轮按 01–14 对账：幂等头、货主授权、缺货记录、库位推荐、404、租户停用过滤器、AI 会话缓存与真实回归结果；含效期/FEFO、货主分配策略、单据阶段状态、安全库存与库存范围筛选，同时列出环境阻塞项 | 全员 |
| [16-支付与结算技术选型.md](16-支付与结算技术选型.md) | 预研不实施：WMS 四类钱的场景盘点、账单核销/银行虚拟账户/持牌聚合/官方 SDK 四方案对比、ADR-06~08、通道技术栈、表结构草案与二清红线 | 后端 / 产品 |

## 三、技术决策（ADR）

| 编号 | 决策 | 理由 | 代价 / 风险 |
| --- | --- | --- | --- |
| ADR-01 | 认证授权用 **sa-token 1.46.0**，pd-tools 只替代「认证 + 用户 + JWT」这部分，其余（`R` 统一响应、`BaseController`、`Entity` 基类、分页、XSS、异常、Dozer）改为自研精简 common 模块，不再引任何 `com.itxinfei` 包 | pd-tools 私服已 502，本地无缓存；其 `javax.servlet` + JWT 体系与 Boot3 不兼容；sa-token 的注解鉴权、Redis 持久化、多端登录正好覆盖需求 | 要自己写约 300 行基础层，接口语义需与前端现有约定（`current/size/ascs/descs`、`like_` 前缀查询）保持一致 |
| ADR-02 | **Nacos 延后**。一期每个服务一份 `application.yml` + 环境变量本地配置，配置项收敛到 `@ConfigurationProperties`；部署阶段再挂配置中心 | 本机没装 Nacos，装 Nacos + 导配置的成本大于收益；配置集中化后迁 Nacos 只是换数据源 | 多环境靠文件管理，上线前必须补配置中心或 K8s ConfigMap，否则改配置要重启 |
| ADR-03 | 运行 **JDK 25 + Spring Boot 4.0.10**（Spring Framework 7.0 / Security 7 / Tomcat 11 / Jackson 3），`maven.compiler.release=25` 编译 | 本机就是 JDK 25；Boot 4 线可用且 sa-token／springdoc／MyBatis-Plus 都有对应 boot4 适配包；4.2.0 依赖本机仓库不可用，统一到 4.0.10 | Boot 4 去掉了 `spring-boot-starter-aop`、默认不再自动装配 `CacheManager`、HTTP 层从 Jackson 2 切到 Jackson 3；sa-token 内部仍用 Jackson 2（不冲突），升级时要逐项回归 |
| ADR-04 | 多租户用 **共享库 + `tenant_id` 行级隔离**（MyBatis-Plus `TenantLineInnerInterceptor`），租户上下文用自研 `TenantContext`，不用 sa-token 的「多账号体系」冒充租户 | 单库便于报表与运维；插件可覆盖绝大多数 CRUD SQL | 所有业务表要加 `tenant_id` 并前置索引；原生 SQL／手写 XML 必须显式带租户条件 |
| ADR-05 | 一期保留 **base-server:8773 / biz-server:8774 双进程**，内部走 HTTP，不上 Feign／Hystrix | 前端 `VUE_APP_BASE_API` 已指向 8773，业务接口也落在同一地址；Hystrix 在 Boot3 下已不可用 | 跨服务调用要自己封装 `RestClient`，超时/重试自己控制；二期若拆服务需重做路由 |
| ADR-06 | 支付与结算**分两层**：结算层为主链，收银台为补充，收银台不写入出入库单据（详见 16） | 出入库是作业流、结算是账务流，合并会导致账单与支付单多对多混乱 | 两套表、两套权限，报表需跨层汇总 |
| ADR-07 | 在线收款只用**官方 SDK**：微信 `wx-java-pay-spring-boot-starter` + 支付宝官方全量 SDK | 通道协议变更跟得上官方，不承担第三方 SDK 停更风险 | 自维护回调验签与通道适配层 |
| ADR-08 | **禁止平台代收代付**，多货主收款只走各货主商户号 / 持牌机构分账 / 银行虚拟账户 | 无牌照资金归集属二清 | 多货主场景接入周期长，依赖银行或持牌机构 |

## 四、优先级

- **P0（M1–M2，必须先通）**：工程可编译可启动；sa-token 登录与权限；仓库/库区/库位/货品/货主/承运商 CRUD；入库单→收货→上架；出库单→拣货→交接；实时库存与库存流水；前端登录去假 token 打通。
- **P1（M3）**：盘点（一盘/复盘）与损益；多租户落地（租户管理 + 行级隔离 + 数据初始化）；PDA 端四个作业页；首页看板与库位视图。
- **P2（M4）**：AI 智能体；IOT/MQTT/InfluxDB 与报警；监控大屏；租户配额与调用审计。

## 五、里程碑

| 里程碑 | 交付判据 |
| --- | --- |
| M1 骨架 | `mvn clean package` 通过；两个应用本地启动；Swagger（`/swagger-ui.html`）可访问；`/users/login` 返回 token，前端真实登录进入首页 |
| M2 主链路 | PC 端完成「建仓库→建库区→建库位→建货品→建入库单→收货→上架→建出库单→拣货→交接」全流程，库存数量对得上 |
| M3 多租户 + PDA | 两个租户并发操作互不可见；PDA 完成收货/上架/拣货/交接/盘点并支持断网续传 |
| M4 智能化 | AI 问答可用且有审计；100 台模拟设备数据可写入 InfluxDB，越界能出报警 |

## 六、本期明确不做

- 不做真实硬件对接：打印机先用浏览器打印，电子秤/称重设备只留接口。
- 不做计费与 SaaS 商业化（租户配额只做限制与提示，不做账单）。
- 不做跨仓调拨、多货主结算、跨境报关。
- 不上 Nacos、不上 K8s、不上 Spring Cloud Gateway（部署形态留到下一轮再定）。

## 七、术语

| 术语 | 含义 |
| --- | --- |
| SKU | 最小库存单位，本项目对应 `goods` + 规格 |
| 库区 / 库位 | 仓库下的物理分区 / 最小存储格，库位视图按行列坐标渲染 |
| 收货 / 上架 | 入库的两个作业环节：收货=清点入库单实收，上架=把货放到库位 |
| 拣货 / 交接 | 出库的两个作业环节：拣货=按任务取货，交接=交给承运商 |
| 一盘 / 复盘 | 盘点两轮：差异在一盘后触发复盘，复盘差异才生成损益 |
| 损益 | 盘盈/盘亏，需审批后调整库存 |
| 遥测 | 设备上报的时序数据（温湿度、电量等） |
| 租户 | 一套独立业务数据的组织（一个仓储公司/一个客户） |

## 八、变更记录

| 日期 | 版本 | 变更 |
| --- | --- | --- |
| 2026-11-29 | v1.6 | 仓库级上架规则：`wms_warehouse` 增加 `putaway_strategy`，支持同货品合并 / 空库位 / 容量优先，仓库页可配置，上架推荐按规则排序，见 15 第十九轮 |
| 2026-11-29 | v1.5 | 货品类别级出库分配策略：`wms_goods_type` 增加 `allocation_strategy`，优先级货品类别 > 货主 > 默认 FEFO，货品类型页可配置，见 15 第十八轮 |
| 2026-11-29 | v1.4 | 租户配额校验：新增用户/仓库前校验 `max_user`、`max_warehouse`，超限返回 6007，0 或空表示不限；同实例内并发新增加锁，见 15 第十七轮 |
| 2026-11-29 | v1.3 | 单据阶段状态与安全库存：入库/出库列表加阶段计数与筛选，详情加阶段条和下一步动作；货品增加安全库存，库存页增加低库存明细、库龄/效期筛选和仓库/货主范围联动，批次计数拆到仓库+货主；共享弹窗正文限高；布局门禁扩展到 stock/receipt/outbound，见 15 第十六轮 |
| 2026-11-29 | v1.2 | 货主级 FIFO/FEFO：`wms_owner` 增加 `allocation_strategy` 默认 FEFO，货主编辑可选先进先出/效期优先，出库拣货按货主策略排序；真实接口验证 FIFO 与 FEFO 两种命中结果，见 15 第十五轮 |
| 2026-11-29 | v1.1 | P1 效期贯通与 FEFO：`wms_stock` 增加生产/到期日并按批次回填，收货带上架、上架写可用库存，库存页显示临期/过期，出库分配效期升序、空效期最后；真实接口验证与迁移见 15 第十四轮 |
| 2026-11-29 | v1.0 | 新增 16 支付与结算技术选型（预研不实施）：四类钱的场景盘点、四方案对比、ADR-06~08（两层结构、官方 SDK、禁二清）、表结构与状态机草案 |
| 2026-11-25 | v0.9 | 需求收口：前后端提交幂等头、上架货主授权与库位推荐、拣货差异按货品汇总落 `wms_shortage`、不存在资源统一 HTTP 404、租户停用每请求过滤器、货品条码唯一、仓库/库区/库位停用与删除校验、上传 50MB 上限、AI 会话与库存版本缓存；真实接口回归见 15 |
| 2026-11-25 | v0.8 | 单号改 `前缀+yyyyMMdd+4位日流水`，修复并发建单/拣货撞号；IOT 采集设备与规则缓存、心跳节流、Influx 批量写入；50 并发不超卖、200 并发混合读写、IDOR 200 次、100 台设备 10 分钟 MQTT 压测完成，新增 14 验收记录 |
| 2026-11-25 | v0.7 | 前端按真实 `permissions` 过滤菜单/路由 + 404 兜底；`/home`、`/ai/status` 放行；权限动作码统一 add/edit/del 并补迁移脚本；MQTT health、慢 SQL、`/actuator/info`；新增 13 收尾记录与 PermissionInterceptor 单测 |
| 2026-11-25 | v0.6 | M3/M4 落地：PDA H5、IOT/MQTT/Influx 真链路、AI 降级、权限拦截+Redis 缓存、登录锁定、审计日志、traceId、actuator 健康组件、出库跨库存行拆分；新增 12 落地记录 |
| 2026-11-25 | v0.5 | M2 落地：出库/拣货/交接、实时库存与流水、盘点/复盘/损益、首页看板全部接通；补齐货主授权库位与基础数据补充接口；前端 `request_1` 改为新请求适配层；新增 11 M2 落地记录 |
| 2026-11-24 | v0.1 | 首版：确立 5 条 ADR、P0–P2 优先级、4 个里程碑、8 份子文档 |
| 2026-11-24 | v0.4 | 后端包名 `com.itheima.wms` → `com.itxinfei.wms` 全量迁移（含 mapper XML namespace、Maven groupId）；前端原地升级到 Vue3.5 + Vite7 + Element Plus，构建链/核心层/登录/布局/工作台完成并 build 通过；新增 10 前端迁移方案 |
| 2026-11-24 | v0.3 | 技术栈对齐最新：Spring Boot **4.2.0**、MyBatis-Plus 3.5.18.1（boot4 starter）、sa-token 1.46.0（boot4 starter + redis-jackson）、springdoc 3.2.1；Boot 4 下移除 `spring-boot-starter-aop` 与 `@EnableCaching`；中间件要求 Redis ≥ 6（本机 6379 为 3.0.504，登录会报 `ERR syntax error`） |
| 2026-11-24 | v0.2 | M1 改造完成：sa-token 登录链路、tenant_id 行级隔离、前端登录去假 token；新增 09 改造记录；补充中间件版本要求 |
