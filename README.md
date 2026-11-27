![心飞 WMS](docs/brand/png/readme-banner-1600x600.png)

<div align="center">

**多租户仓储执行系统**

入库 · 上架 · 拣货 · 交接 · 盘点 · 库存 · PDA · AI · IOT

![Java 25](https://img.shields.io/badge/Java-25-2563eb?style=flat-square)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.3-2563eb?style=flat-square)
![Vue](https://img.shields.io/badge/Vue-3.5-2563eb?style=flat-square)
![MySQL](https://img.shields.io/badge/MySQL-8.4%20LTS-2563eb?style=flat-square)
![License](https://img.shields.io/badge/License-Apache--2.0-2563eb?style=flat-square)

</div>

**是什么：** 多租户仓储执行系统，覆盖入库、上架、出库、拣货、交接、盘点、库存、PDA、AI 只读工具和 IOT 设备监控。

## 关键数字

| 性能 | 并发 | 质量 | 智能 |
| --- | --- | --- | --- |
| **P95 103ms**<br>10 万行分页 | **0 超卖**<br>50 并发扣减 | **55/55**<br>布局门禁 | **12 个**<br>AI 只读工具 |

## 优势亮点

**业务链路**

- **全链路闭环**：入库单 → 收货 → 待上架 → 上架 → 可用库存；出库单 → 分配 → 拣货 → 缺货 → 交接 → 出库完成；盘点 → 差异 → 复盘/损益。
- **收货按作业维度拆单**：按库区 + 货主 + 作业组拆任务，任务边界清晰。
- **上架有约束**：货主授权库位 + 容量/承重/体积/冷链校验 + 库位推荐；落库原子扣减容量。
- **缺货不堵单**：允许部分分配；缺货留记录，剩余继续执行；交接闭环后才算出库完成。
- **盘点可落地**：任务、差异正负分色、复盘、转损益；待盘点差异不伪造为 0。

**库存与并发**

- **库存三口径**：可用、冻结、待上架分开；收货先落待上架，上架后转可用；分配先冻结，交接后扣减。
- **流水只追加**：入库、上架、分配、拣货、交接、盘点、损益全记流水；来源单号、类型、操作人、时间可追。
- **并发不超卖**：状态推进用 CAS 条件更新 + 幂等键 + `X-Request-Id`；50 并发扣减实测不超卖。
- **单号统一**：`前缀 + yyyyMMdd + 4 位日流水`，入库、出库、任务、盘点同一套规则。

**权限与多租户**

- **行级隔离**：共享库 + `tenant_id`；`TenantContext` + MyBatis-Plus `TenantLineInnerInterceptor` 自动拼租户条件。
- **租户停用即拦截**：租户停用过滤器兜底，停用租户不能继续调业务接口。
- **后端真校验**：Sa-Token RBAC；菜单、路由、按钮按真实权限码过滤；动作码 `add/edit/del`。
- **越权不探测**：越权、无权限、资源不存在统一 HTTP 404；200 个不存在 id 实测全部 404。
- **审计可追溯**：审计表 append-only；`X-Request-Id` 贯穿请求；AI 调用、场景日志、慢 SQL、Actuator、MQTT 健康可查。

**移动作业与智能**

- **PDA 全流程**：uni-app H5/App；收货、上架、拣货、交接、盘点；扫码键盘模拟 800ms 识别。
- **设备绑定与离线**：未登记设备拒绝绑定；同设备后登录账号踢前一个；离线队列，离线进入只允许本机登录过的设备。
- **AI 只读可控**：12 个只读工具；权限码校验；最多 4 轮；Redis 保留 10 轮/30 分钟；库存版本缓存 5 分钟；默认 `ai.enabled=false`。
- **AI 不碰写操作**：只查数据、给建议；改单、改库存、删除一律拒绝并提示人工处理；数字必须来自本地工具查库。
- **IOT 可压测**：EMQX/MQTT + InfluxDB 时序 + 报警规则 + 报警记录；100 台设备 10 分钟压测跑过。

**性能、UI 与工程**

- **性能有数**：10 万行分页 P95 103ms；200 混合读写 P95 144ms；200 行详情 P95 65ms；首页四接口 P95 174ms。
- **UI 有门禁**：`DESIGN.md` 约束 token；1280/1366/1440/1920 + 125%/150% 缩放验收；布局门禁 55/55；新增裸样式和 `!important` 为 0。
- **工程模块化**：Maven 五模块；`8773 base` / `8774 biz` 可分开部署；springdoc 接口文档；依赖漏洞扫描退出码 0。
- **交付齐全**：Logo、图标、Banner、品牌板、分享图；数据库脚本、部署方案、需求收口、验收记录都在 `docs/`。

## 功能

| 模块 | 能力 |
| --- | --- |
| 基础资料 | 仓库、库区、库位、货品、货主、承运商、作业组 |
| 入库 | 入库单、收货任务、待上架库存、上架任务 |
| 出库 | 出库单、库存分配、拣货、缺货、交接 |
| 库存 | 可用/冻结/待上架、流水、损益、手工冻结 |
| 盘点 | 盘点单、任务、差异、复盘 |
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

<div align="center">
<img src="docs/images/screens/pda-login.png" width="320" alt="PDA 登录">
</div>

## 架构

```text
管理端 Vue3 ─┐
PDA uni-app ─┼─ /api ─> base 8773  登录 / 租户 / 权限 / 主数据
             └─ /api ─> biz  8774  入库 / 出库 / 库存 / 盘点 / AI / IOT
                                  ├─ MySQL 8.4.13
                                  ├─ Redis 8.10.3
                                  ├─ EMQX / MQTT
                                  └─ InfluxDB
```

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

## 性能与质量

| 场景 | 结果 |
| --- | --- |
| 10 万行分页，50 并发 / 200 请求 | P95 103ms |
| 200 混合读写 | P95 144ms |
| 50 并发扣减 | 不超卖 |
| 200 行详情 | P95 65ms |
| 首页四接口，20 并发 / 200 请求 | P95 174ms |
| 200 个不存在资源 id | 全部 404 |
| 管理端布局门禁 | 55/55 PASS |
| OWASP dependency-check | 退出码 0 |

## 品牌资产

<div align="center">
<img src="docs/brand/png/brand-board-1600x1200.png" width="82%" alt="心飞 WMS 品牌板">
</div>

完整资产在 [`docs/brand`](docs/brand)：

- 11 个 SVG 源文件
- 94 个 PNG
- 28 个站点图标文件（27 个 PNG + 多尺寸 ICO）
- 1600×600 Banner、1600×1200 品牌板、1200×630 分享图
- 管理端 favicon、PWA manifest、侧栏、登录页、PDA 登录页已接入

## 边界

- AI 真实 Key 未配置，`ai.enabled=false`
- IOT MQTT 默认关闭，100 台设备压测为模拟数据
- 未做生产部署和长时间稳定性压测

## License

Apache-2.0，见 [LICENSE](LICENSE)。

仓库：[https://gitee.com/itxinfei/xfwms](https://gitee.com/itxinfei/xfwms)
