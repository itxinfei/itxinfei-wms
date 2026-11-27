![心飞 WMS](docs/brand/png/readme-banner-1600x600.png)

# 心飞 WMS

**多租户仓储执行系统。**

覆盖入库、上架、出库、拣货、交接、盘点、库存、PDA、AI 只读工具和 IOT 设备监控。

![Java 25](https://img.shields.io/badge/Java-25-2563eb?style=flat-square)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.3-2563eb?style=flat-square)
![Vue](https://img.shields.io/badge/Vue-3.5-2563eb?style=flat-square)
![MySQL](https://img.shields.io/badge/MySQL-8.4%20LTS-2563eb?style=flat-square)
![License](https://img.shields.io/badge/License-Apache--2.0-2563eb?style=flat-square)

## 优势亮点

- **链路闭合**：入库单 → 收货 → 待上架 → 上架 → 可用库存；出库单 → 分配 → 拣货 → 缺货 → 交接 → 出库完成；盘点 → 差异 → 损益。
- **库存三口径**：可用、冻结、待上架分开；库存流水 append-only，每笔可追到来源单。
- **并发不超卖**：状态推进用 CAS + 幂等键 + `X-Request-Id`；50 并发扣减实测不超卖。
- **多租户真隔离**：共享库 + `tenant_id` 行级隔离 + 租户停用过滤器；权限码、菜单、路由同时校验。
- **越权不探测**：后端权限校验，越权、资源不存在统一 HTTP 404；200 个不存在 id 实测全部 404。
- **上架有约束**：货主授权库位 + 容量/承重/体积/冷链推荐 + 上架原子扣减。
- **缺货可继续**：允许出库部分分配，缺货留记录，不把整张单卡死。
- **PDA 可用**：uni-app H5/App，扫码、收货、上架、拣货、交接、盘点、离线队列。
- **AI 只读**：12 个只读工具，权限校验、4 轮上限、审计、Redis 保留 10 轮/30 分钟；默认关闭，不碰写操作。
- **IOT 可压测**：EMQX/MQTT + InfluxDB + 报警；100 台设备 10 分钟压测跑过。
- **性能有数**：10 万行分页 P95 103ms；200 混合读写 P95 144ms；首页四接口 P95 174ms。
- **UI 有门禁**：1280–1920 多视口 + 125%/150% 缩放；布局门禁 55/55，新增裸样式和 `!important` 为 0。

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
