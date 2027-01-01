<p align="center"><img src="docs/brand/banner.png" alt="ITXINFEI WMS · multi-tenant warehouse execution system" width="100%"/></p>

<h1 align="center">ITXINFEI WMS</h1>

<p align="center">
  <b>A multi-tenant warehouse execution system: inbound, putaway, picking, handover, stocktaking and inventory — the PC admin and PDA share one stock model</b><br/>
  2 runnable services (base 8773 + biz 8774) + 3 shared modules; CAS oversell protection, batch/expiry traceability, offline PDA work, read-only AI tools and IoT monitoring
</p>

<p align="center">
  <b>GitHub Pages</b>　
  <a href="https://itxinfei.github.io/itxinfei-wms/"><b>🌐 Home</b></a> ·
  <a href="https://itxinfei.github.io/itxinfei-wms/demo/admin/"><b>🖥 Admin Demo</b></a> ·
  <a href="https://itxinfei.github.io/itxinfei-wms/demo/pda/"><b>📟 PDA Demo</b></a> ·
  <a href="https://itxinfei.github.io/itxinfei-wms/demo/screen/"><b>📊 Stock Board</b></a>
</p>

<p align="center">
  <b>Cloudflare</b>　
  <a href="https://itxinfei-wms.pages.dev/"><b>🌐 Home</b></a> ·
  <a href="https://itxinfei-wms.pages.dev/demo/admin/"><b>🖥 Admin Demo</b></a> ·
  <a href="https://itxinfei-wms.pages.dev/demo/pda/"><b>📟 PDA Demo</b></a> ·
  <a href="https://itxinfei-wms.pages.dev/demo/screen/"><b>📊 Stock Board</b></a>
</p>

<p align="center">
  <a href="https://gitee.com/itxinfei/itxinfei-wms" target="_blank">Gitee</a> ·
  <a href="https://github.com/itxinfei/itxinfei-wms" target="_blank">GitHub</a> ·
  <a href="https://gitee.com/itxinfei/itxinfei-wms/releases">Releases</a>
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

<p align="center"><a href="README.md">简体中文</a> · <b>English</b></p>

<p align="center"><sub>Demo sites use static mock data and do not connect to a real backend. Entry access code is <code>itxinfei</code> (same on Cloudflare and GitHub Pages); the demo account <code>admin / 123456</code> is prefilled on every client login page — just click Sign in. Deploy the full backend locally following Getting started. GitHub Pages is the backup mirror.</sub></p>

---

## What it is

A multi-tenant warehouse execution system that runs real interfaces locally: from inbound documents to stock movements, from the PC admin to the PDA, and from permissions to audit. Inbound, outbound and stocktaking are the three main lines, and every stock movement can be traced back to its source document.

## Three main lines

```text
Inbound:  inbound order → receiving task → pending putaway → putaway → available stock
Outbound: outbound order → stock allocation → picking → shortage / handover → completed
Count:    count sheet → count task → variance → recount / gain-loss
```

Every stage carries a counter, a progress bar and the next action. Cancellation is only allowed before any actual work has happened and before picking starts; cancelling rolls stock back and keeps the audit trail.

## 60 seconds: pain points → how it is solved

| Concern | Answer |
| --- | --- |
| Stock that does not reconcile | Three measures (available / frozen / pending putaway); batch, expiry and stock movement all trace to a source document |
| Overselling under concurrency | CAS conditional update + idempotency key + `X-Request-Id`; 50 concurrent deductions, 0 oversold in the test |
| Shortage blocking the order | Partial allocation allowed; shortage recorded, the rest continues; outbound completes only after handover |
| Random putaway | Location chosen by rule — same-SKU consolidation / empty location / capacity first — then validated for authorisation, capacity, load, volume and cold chain |
| Wrong batch shipped | Allocation strategy: item category &gt; owner &gt; default FEFO; FIFO by inbound time, FEFO by expiry |
| Stocktaking as a formality | Tasks, positive/negative variance in colour, recount, conversion to gain/loss; variances are never forced to zero |
| Tenant data leaking | `tenant_id` row-level isolation plus backend RBAC; unauthorised and non-existent both return 404 |
| Unlimited tenant accounts | `max_user` and `max_warehouse` checked before creation; over the limit returns 6007 |
| PDA-only on the floor | uni-app H5/App: receiving, putaway, picking, handover, counting; offline queue and device binding |

## Key numbers

From the repository's own stress scripts, test records and gate reports (not theoretical values):

- **100,000-row pagination: P95 103 ms**
- **50 concurrent deductions: 0 oversold**
- **Admin layout gate: 70/70 PASS** (14 routes × 5 viewports)
- **12 read-only AI tools**, all behind permission checks

Structure statistics measured from this repository (excluding `target/archive/node_modules`):

- **2** runnable services (`wms-base-server` :8773, `wms-biz-server` :8774) + **3** shared modules (`wms-common`, `wms-entity`, `wms-mapper`), **5** Maven modules in total
- **244** Java files, **36** controllers, **43** mappers, **12** `@Test` methods, **89** vue/tsx files
- Environment: **JDK 25 / Maven / Node 24.16.0** (see `.nvmrc`), MySQL 8.4.13, Redis 8.10.3

> The database scripts under `docs/sql` are internal material and are not distributed with the repository, so table counts are not verified from the clone.

## Why it stands out

- **Stateful end to end** — inbound stages 1→2→4→5→6 and outbound stages are filterable, with detail progress bars and next actions; exceptions are recorded.
- **No oversell** — three stock measures + CAS + idempotency; 50 concurrent deductions with 0 oversold; cancelling an outbound order releases frozen stock.
- **No blocked orders on shortage** — partial allocation, shortage records, the remainder continues; outbound completes only after handover.
- **Rules for putaway and allocation** — warehouse-level putaway rule (MERGE / EMPTY / CAPACITY); outbound allocation supports owner-level and category-level FIFO/FEFO.
- **Hard multi-tenant boundary** — row-level isolation + backend permissions + unified 404; user and warehouse creation is capped by plan quotas.
- **Floor and AI do not overstep** — PDA five flows work offline; AI is read-only, its 12 tools all pass permission checks, and write operations are refused.

## Capabilities

| Module | Implemented |
| --- | --- |
| Master data | Warehouses, zones, locations, SKUs, categories, owners, carriers, work groups; putaway rules, owner allocation strategy, barcode label printing |
| Inbound | Inbound orders, receiving tasks, pending putaway, putaway tasks, batch/expiry, over-receipt interception, A4/A5 printing |
| Outbound | Outbound orders, allocation, partial shortage, picking tasks, handover tasks, cancel rollback, A4/A5 printing |
| Stock | Available/frozen/pending, batch expiry, safety stock, near/expired labels, scope filtering, movement ledger, freeze/unfreeze, gain/loss |
| Stocktaking | Count sheets, count tasks, variance, recount, conversion to gain/loss |
| System & permissions | Tenant quota, users, roles, menus, button permissions, login lockout, audit log |
| PDA | Login, receiving, putaway, picking, handover, counting; scan, device binding, offline queue |
| AI | 12 read-only tools, permission checks, session memory, stock cache, injection refusal, primary/backup channels, channel config page |
| IoT | MQTT ingestion, InfluxDB time series, alarm rules/records, device detail/trend, alarm export |

## Screenshots

> Screenshots come from the local development environment with test data.

<table>
  <tr>
    <td width="50%"><img src="docs/images/screens/dashboard.png" alt="Workbench"></td>
    <td width="50%"><img src="docs/images/screens/receipt.png" alt="Inbound order"></td>
  </tr>
  <tr>
    <td width="50%"><img src="docs/images/screens/outbound.png" alt="Outbound order"></td>
    <td width="50%"><img src="docs/images/screens/stock.png" alt="Stock query"></td>
  </tr>
</table>

<p align="center"><sub>Workbench · Inbound order · Outbound order · Stock query</sub></p>

<div align="center">
<img src="docs/images/screens/pda-login.png" width="320" alt="PDA login">
</div>

<p align="center"><sub>PDA login · scan-to-work entry</sub></p>

## Architecture

```text
Admin Vue 3 ─┐
PDA uni-app ──┴─ /api ─┬─ base 8773   login / tenant / permissions / master data
                       └─ biz  8774   inbound / outbound / stock / count / AI / IoT
                                      ├─ MySQL 8.4.13
                                      ├─ Redis 8.10.3
                                      ├─ EMQX 6.3 / MQTT
                                      └─ InfluxDB 3.12.1
```

The two backend services can be deployed separately; the frontend routes by path.

## Tech stack

| Layer | Choice |
| --- | --- |
| Backend | Java 25, Spring Boot 4.0.10, MyBatis-Plus 3.5.18.1, Sa-Token 1.46.0 |
| Data | MySQL 8.4.13 LTS, Redis 8.10.3 |
| IoT | EMQX 6.3.0, MQTT, InfluxDB 3.12.1 Core |
| Admin | Vue 3.5.46, TypeScript 6.0.3, Vite 8.4.1, Element Plus 2.14.9, Vue Router 5.6.0 |
| PDA | uni-app + Vue 3 + Vite 5 |
| Engineering | Maven multi-module, `8773 base` / `8774 biz` |

## Getting started

Requirements: JDK 25, Maven, Node.js 24.16.0 (see `.nvmrc`), MySQL 8.4.13, Redis 8.10.3.

```bash
# 1. Initialise the database: run V*.sql in docs/sql in filename order (internal material, not distributed)
# 2. Install shared modules for the first time
mvn -DskipTests install

# 3. Base service 8773
mvn -f wms-base-server/pom.xml spring-boot:run

# 4. Business service 8774
mvn -f wms-biz-server/pom.xml spring-boot:run

# 5. Admin console, default :5173
cd wms-admin-vue
npm install
npm run dev

# 6. PDA H5
cd wms-pda
npm install
npm run dev:h5
```

Development environment: tenant `default`, account `admin`, password `123456`; change these in production.

## Boundaries

- AI is off by default and requires an external model key; no real key is committed, and real-model effect has not been production-validated.
- IoT only connects to EMQX simulated devices and stress data; no real hardware is connected. The 100-device/10-minute figure is a stress result, not a site-scale claim.
- Printing covers browser A4/A5 inbound/outbound orders and 60×40 / 50×30 / 100×150 mm barcode labels; real printers, label printers and scanner guns have not been field-accepted.
- PDA flows (login binding, task list, count submission, keyboard-simulated scan) pass on AVD; camera scanning, scanner guns, the 20-order offline queue and real devices are not yet verified.
- The tenant quota lock is a single-JVM lock; multi-instance deployment needs a database row lock or distributed lock.
- No production deployment or long-run stability stress test; it must not be marketed as production-ready.

## License

Apache-2.0, see [LICENSE](LICENSE).

## Contact

Technical questions, bug reports, cooperation and commercial licensing:

- Email: [itxinfei@gmail.com](mailto:itxinfei@gmail.com)
- QQ: 747011882 · QQ group: [661543188](https://qm.qq.com/cgi-bin/qm/qr?k=gNgch-wCkfUu-QbI7DZSudrax2BN7vY0)
- Personal homepage: [https://itxinfei.github.io](https://itxinfei.github.io) (scan to visit)
  <img src="wechat-qr.jpg" alt="ITXINFEI personal homepage QR code" width="160">
- Gitee: [gitee.com/itxinfei](https://gitee.com/itxinfei) · GitHub: [github.com/itxinfei](https://github.com/itxinfei)
