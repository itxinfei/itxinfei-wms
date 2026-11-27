![心飞 WMS · 多租户仓储执行系统](docs/brand/png/readme-banner-1600x600.png)

<div align="center">

**多租户仓储执行系统**

入库、上架、拣货、交接、盘点，一条作业链跑到底

![Java 25](https://img.shields.io/badge/Java-25-2563eb?style=flat-square)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.3-2563eb?style=flat-square)
![Vue](https://img.shields.io/badge/Vue-3.5-2563eb?style=flat-square)
![MySQL](https://img.shields.io/badge/MySQL-8.4%20LTS-2563eb?style=flat-square)
![License](https://img.shields.io/badge/License-Apache--2.0-2563eb?style=flat-square)

</div>

> 仓库里最贵的不是软件，是错发一单之后的那通电话。

心飞 WMS 是一套能真正跑起来的多租户仓储执行系统。它没有把力气花在演示页上，而是花在四件最容易被忽略、出问题又最贵的事：**库存别算错、任务别卡住、异常别丢、权限别穿透**。

这套代码不是教程里的 CRUD 演示。入库、上架、出库、拣货、交接、盘点、库存流水、PDA 扫码、AI 只读工具、IOT 设备监控，都在同一条链上；状态机、幂等、并发扣减、租户隔离、权限校验和审计日志，也都落到了具体实现里。

## 一、它到底管什么

一条完整的作业链，长这样：

```text
入库单 → 收货任务 → 待上架库存 → 上架任务 → 可用库存
   ↓
出库单 → 库存分配 → 拣货任务 → 缺货记录 → 交接任务 → 出库完成
   ↓
盘点单 → 盘点任务 → 差异 → 复盘/损益 → 库存流水
```

| 模块 | 覆盖内容 | 关键点 |
| --- | --- | --- |
| 基础资料 | 仓库、库区、库位、货品、货主、承运商、作业组 | 编码/名称双行展示，库位容量、承重、体积、冷链属性 |
| 入库 | 入库单、收货任务、待上架库存、上架任务 | 按库区 + 货主 + 作业组拆单；收货完成落待上架，不直接变可用 |
| 出库 | 出库单、库存分配、拣货、缺货、交接 | 允许部分分配；缺货留记录；交接闭环后才算出库完成 |
| 库存 | 可用、冻结、待上架、库存流水、损益、手工冻结 | 扣减走条件更新；流水只追加不修改；每一笔都能追到来源单 |
| 盘点 | 盘点单、盘点任务、差异、复盘 | 差异正负分色；待盘点差异不伪造 0；复盘后可转损益 |
| 设备 | PDA、IOT 设备、MQTT、InfluxDB、报警 | PDA 扫码键盘模拟 800ms 识别；IOT 报警规则和时序数据 |
| 智能 | AI 助手、只读工具、审计、场景日志 | 12 个只读工具，权限码校验，4 轮上限，默认关闭 |

## 二、几个真有用的设计

### 1. 库存不是一张表，是一组账

很多 WMS 的库存表只有一个 `qty`，入库加、出库减，看起来简单，月底一盘点就对不上。心飞 WMS 把库存拆成 **可用、冻结、待上架** 三个口径，收货完成先落待上架，上架后才转可用；出库分配先冻结，交接后才真正扣减。

库存流水是 append-only 的：入库、上架、分配、拣货、交接、盘点、损益，每一步都写一条，来源单号、来源类型、操作人、时间都在。出了问题不用翻聊天记录，直接查流水。

### 2. 状态机不是画着玩的

入库、上架、拣货、交接、盘点，每个任务都有明确状态，不允许从「待作业」直接跳到「已完成」。推进状态时用 **CAS 条件更新 + 幂等键 + `X-Request-Id`**，重复请求不会重复扣库存，也不会把已经完成的单子再执行一遍。

这不是「防御性编程」的装饰。出库扣减做了 50 并发实测，最终库存没有超卖；重复执行同一个作业请求，第二次会被状态条件挡住。

### 3. 上架有约束，不是想放哪就放哪

上架任务会先看 **货主授权库位**，再看库位容量、承重、体积和冷链要求，然后给推荐库位。上架落库时原子扣减目标库位可用容量，不会出现两个任务同时抢同一个库位、最后一个放不进去的情况。

推荐是建议，不是强制；作业员可以扫别的库位，但系统会把约束和占用结果记下来。

### 4. 缺货和部分出库是正常业务，不是异常弹窗

真实仓库不可能每次都库存充足。心飞 WMS 允许出库单部分分配，拣货时缺货可以记录缺货数量，剩下的继续走，不把整张单卡死。缺货记录会进入后续补货/处理视图，交接时也能看到差异。

把「缺货」当成正常状态处理，比弹一个「库存不足」然后让用户重来，更接近仓库的实际情况。

### 5. 多租户不是加个 `tenant_id` 就完事

系统用共享库 + `tenant_id` 行级隔离：请求进来先落 `TenantContext`，MyBatis-Plus 的 `TenantLineInnerInterceptor` 自动拼租户条件，租户停用过滤器再兜一层。菜单、路由、按钮权限按真实权限码过滤，不是前端写死。

后端接口做权限码校验；查不到、越权、资源不存在，统一走 HTTP 404，不给你「这个 id 存在但你没权限」的探测空间。200 个不存在的 id 实测全部 404。

### 6. AI 只读，不碰写操作

AI 助手不是挂个聊天框让你「帮我改库存」。它只有 12 个只读工具：库存、货品、货主、入库单、出库单、库存流水、待办、库区占用、库位、报警、汇总、储位推荐。每次调用都过权限码，最多 4 轮，调用和回答都写审计与场景日志；会话上下文在 Redis 保留 10 轮、30 分钟，库存版本缓存 5 分钟。

模型只负责组织语言，数字必须来自本地工具查库。查不到就说查不到，不允许编。真实 Key 没配置时 `ai.enabled=false`，主流程完全不受影响。

### 7. IOT 不是一块大屏

设备走 EMQX/MQTT Topic 接入，时序数据落 InfluxDB，报警规则在业务侧判断，报警记录可查、可确认。100 台设备 10 分钟的压测跑过，不是为了截图好看，是为了确认消息堆积和写入不会把业务线程拖死。

MQTT 默认关闭，没配 broker 时不影响入库出库。

## 三、为什么不是又一个 CRUD 脚手架

| 常见做法 | 心飞 WMS |
| --- | --- |
| 列表能跑就行 | 作业状态机 + CAS + 幂等 + 重复执行保护 |
| 权限靠前端隐藏菜单 | 后端权限码 + 路由过滤 + 菜单树 + 越权/不存在资源统一 404 |
| 多租户就多建几个库 | 共享库行级隔离 + 租户停用过滤器 |
| 性能靠感觉 | 10 万行分页 P95 103ms；200 混合读写 P95 144ms；50 并发扣减不超卖 |
| 日志靠 `grep` | `X-Request-Id`、审计表、慢 SQL、Actuator、MQTT 健康 |
| UI 靠模板拼 | 1280–1920 多视口 + 125%/150% 缩放验收，布局门禁 + stylelint |
| 文档只写「快速开始」 | 品牌资产、部署方案、需求收口、验收记录都在 `docs/` |

再说直白一点：这套系统最值钱的地方不是页面数量，而是**链路闭合**。收货完成不等于入库完成，入库完成不等于库存可用，出库单审核不等于货已出门。每个「等于」之间，都有一条任务、一次状态推进和一条流水。

## 四、界面

截图使用本地测试数据，重点看信息密度、列宽和状态表达，不看数据本身。

![工作台](docs/images/screens/dashboard.png)

*工作台：今日入库/出库、库存概览、待办任务、库区占用和快捷入口。*

![入库单](docs/images/screens/receipt.png)

*入库单：仓库、货主、计划到货时间、状态和明细入口在一屏内读完。*

![出库单](docs/images/screens/outbound.png)

*出库单：计划出库、库存分配、拣货和交接状态能顺着看下去。*

![库存查询](docs/images/screens/stock.png)

*库存查询：货主、批次、库位、可用/冻结数量，1280 宽也不截断。*

<img src="docs/images/screens/pda-login.png" width="360" alt="PDA 登录">

*PDA 登录：扫码绑定设备；未登记设备会被拒绝绑定，离线进入只允许本机登录过的设备。*

管理端不是「所有字段都塞进表格」。列宽做了预算，长字段用主副两行，详情下沉到抽屉；1280、1366、1440、1920 和 125%/150% 缩放都做过截图验收。UI 约束写在 `DESIGN.md` 里，颜色、间距、圆角只走 token，不靠 `!important` 压组件库。

## 五、技术栈

| 层 | 选型 |
| --- | --- |
| 后端 | Java 25、Spring Boot 4.1.3、MyBatis-Plus 3.5.18.1、Sa-Token 1.46.0、springdoc 3.2.1 |
| 数据库 | MySQL 8.4.13 LTS，Redis 8.10.3 |
| IOT | EMQX 6.3.0、MQTT、InfluxDB 3.12.1 Core、Actuator |
| 管理端 | Vue 3.5.24、TypeScript 5.9.3、Vite 7.2.2、Element Plus 2.11、vue-router 4.6.3、axios 1.13.2 |
| PDA | uni-app + Vue 3 + Vite 5，H5 / App 双端 |
| 工程 | Maven 多模块，双进程 `8773 base` / `8774 biz`；前端 `wms-admin-vue`；PDA `wms-pda` |
| 质量 | stylelint、UI 样式守卫、布局门禁、Playwright 截图、OWASP dependency-check |

后端拆成 `wms-common`、`wms-entity`、`wms-mapper`、`wms-base-server`、`wms-biz-server` 五个模块。基础服务管登录、租户、用户、菜单、字典和主数据；业务服务管入库、出库、库存、盘点、AI、IOT。两个进程可以分开部署，也可以本地一起跑。

## 六、跑起来

### 1. 准备中间件

- JDK 25
- Maven 3.9+
- Node.js 20+
- MySQL 8.4.13，库名 `xfwms`，字符集 `utf8mb4`
- Redis 8.x
- 可选：EMQX、InfluxDB（不启用 IOT 时不需要）

数据库初始化脚本在 `docs/sql/`，按文件名日期和序号执行；完整的中间件接入、端口和数据导入说明见 [`docs/deployment/中间件与数据部署方案.md`](docs/deployment/中间件与数据部署方案.md)。数据源和 Redis 地址改两个服务各自的 `src/main/resources/application.yml`。

### 2. 启动后端

开两个终端：

```bash
# 基础服务：8773
mvn -pl wms-base-server -am spring-boot:run

# 业务服务：8774
mvn -pl wms-biz-server -am spring-boot:run
```

Swagger UI：`http://localhost:8773/swagger-ui.html` 和 `http://localhost:8774/swagger-ui.html`。

### 3. 启动管理端

```bash
cd wms-admin-vue
npm install
npm run dev
```

浏览器打开 `http://127.0.0.1:5173`，开发环境默认账号：

```text
租户：default
账号：admin
密码：123456
```

### 4. 启动 PDA

```bash
cd wms-pda
npm install
npm run dev:h5
```

PDA 登录时需要填写服务器地址、租户码和设备编码。未登记设备会被拒绝绑定；同一设备后登录的账号会踢掉前一个。离线进入只允许本机登录过的设备。

### 5. 交付前自检

```bash
cd wms-admin-vue
npm run ui:check
npm run ui:layout
npm run build
```

这三个命令分别查样式裸值/`!important`、布局溢出和构建。布局门禁有 FAIL 不交付，不是建议。

## 七、目录

```text
xfwms/
├── wms-common/          通用返回、异常、租户上下文、工具
├── wms-entity/          实体、DTO、查询对象
├── wms-mapper/          MyBatis Mapper 与 XML
├── wms-base-server/     登录、租户、用户、菜单、字典、主数据（8773）
├── wms-biz-server/      入库、出库、库存、盘点、AI、IOT（8774）
├── wms-admin-vue/       Vue3 管理端
├── wms-pda/             uni-app 手持端
├── docs/
│   ├── brand/           Logo、icon、Banner、品牌板、社交分享图
│   ├── images/          界面截图与业务图
│   ├── sql/             数据库初始化与增量脚本
│   ├── deployment/      中间件与数据部署
│   └── requirements/    需求、架构、验收记录
└── DESIGN.md            管理端 UI 规范
```

## 八、品牌资产

Logo 是「心形 + 向上箭头」：心代表服务和「心飞」的心，箭头代表履约方向，也代表「飞」。透明箭头是挖出来的，不是叠一个白色图形，所以反白版、深色版、16px 小图标都能用同一套源文件。

![心飞 WMS 品牌板](docs/brand/png/brand-board-1600x1200.png)

完整资产在 [`docs/brand`](docs/brand)：

- `source/`：11 个 SVG 源文件，横标、竖标、图形标、反白版、单色版、应用图标、maskable 图标
- `png/`：94 个 PNG，92 个尺寸图（横标 1440/960/480/240 四档，竖标 960/480/240 三档，图形标 1024 到 16 八档，应用图标 1024 到 16 共 23 档）+ 2 张展示图
- `icons/`：28 个站点图标文件，27 个 PNG + `favicon.ico`，favicon、Apple Touch、Android、maskable、Windows 全套
- `social/`：1200×630 分享卡片
- `readme-banner.html`、`brand-board.html`、`social-preview.html`：展示图排版源文件

管理端 favicon、PWA manifest、侧栏 Logo、登录页品牌标、PDA 登录页图标都已接入新品牌。旧「元蜂 WMS」和黄色蜜蜂素材不再使用。

## 九、验证与边界

已经实测过的：

- 10 万行分页，50 并发、200 请求，P95 103ms
- 200 混合读写，P95 144ms；50 并发扣减，最终库存不超卖
- 200 行详情，P95 65ms
- 首页四个接口，20 并发、200 请求，P95 174ms
- 200 个不存在的资源 id，全部 HTTP 404
- OWASP dependency-check 退出码 0
- 管理端 1280/1366/1440/1920 多视口截图，125%/150% 缩放检查；本次 UI 改动新增裸样式和 `!important` 为 0

还没做或默认关闭的：

- AI 真实 Key 未配置，`ai.enabled=false`；工具调用链和审计逻辑已实现，真实模型效果需要接 Key 后复测
- IOT MQTT 默认关闭，未接真实设备；100 台设备压测是模拟数据
- PDA HBuilderX 云打包未完成登录，真实 Android 设备上的扫码、离线队列还需要一轮现场验证
- 没有做生产环境部署和长时间稳定性压测，性能数据来自开发机本地 MySQL/Redis
- 对象存储、消息队列等中间件没有强行塞进主流程，当前版本不依赖它们也能跑

这些边界写出来，不是为了显得谦虚，是为了让后面接手的人知道该先验什么。

## 十、License

Apache License 2.0，见 [LICENSE](LICENSE)。

仓库：[https://gitee.com/itxinfei/xfwms](https://gitee.com/itxinfei/xfwms)

如果这套东西帮你少加了一次班，欢迎点个 Star；如果它在哪里坑了你，直接提 Issue，最好带上复现步骤和 `X-Request-Id`。
