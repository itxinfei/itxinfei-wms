# Xinfei WMS (xfwms)

[中文](README.md) · English

A multi-tenant warehouse execution system: inbound, outbound and stocktaking as the three main lines, with PDA operation on the floor and inventory that can always be traced back to its source document.

## Three main lines

```text
Inbound:  receipt → receiving task → pending putaway → putaway → available stock
Outbound: issue → allocation → picking → shortage / handover → completed
Count:    count sheet → count task → variance → recount / gain-loss
```

Every stage carries a counter, a progress bar and the next action. Cancellation is only allowed before any actual work has happened and before picking starts; cancelling rolls stock back and keeps the audit trail.

## What it handles

| Concern | Answer |
| --- | --- |
| Stock that does not reconcile | Three measures (available / frozen / pending putaway); batch, expiry and stock movement all trace to a source document number |
| Overselling under concurrency | CAS conditional update + idempotency key + `X-Request-Id`; 50 concurrent deductions, 0 oversold in test |
| Shortage blocking the order | Partial allocation allowed; shortage recorded, the rest continues; outbound completes only after handover |
| Random putaway | Location chosen by rule — same SKU consolidation / empty location / capacity first — then validated for authorisation, capacity, load, volume and cold chain |
| Wrong batch shipped | Allocation strategy: item category > owner > default FEFO; FIFO by inbound time, FEFO by expiry |
| Stocktaking as a formality | Tasks, positive/negative variance in colour, recount, conversion to gain/loss; variances are never forced to zero |
| Tenant data leaking | `tenant_id` row-level isolation plus backend RBAC; unauthorised and non-existent both return 404 |
| Unlimited tenant accounts | `max_user` and `max_warehouse` checked before creation; over the limit returns 6007 |
| PDA-only on the floor | uni-app H5/app: receiving, putaway, picking, handover, counting; offline queue and device binding |

## Measured

10,000-row pagination at P95 103 ms; 50 concurrent deductions with 0 oversold.

## Tech stack

Java 25, Spring Boot 4.0.10, MyBatis-Plus 3.5.18.1, Sa-Token 1.46.0, MySQL 8.4.13 LTS, Redis 8.10.3, EMQX 6.3.0 with MQTT and InfluxDB 3.12.1 for IoT, Vue 3.5.46 + TypeScript 6.0.3 + Vite 8.4.1 + Element Plus 2.14.9 on the admin side, uni-app + Vue 3 for PDA. Maven multi-module: `8773` base server, `8774` business server.

## Getting started

JDK 25, Maven, Node.js, MySQL 8.4.13 and Redis 8.10.3. Initialise the database from `docs/sql` in filename order, then:

```bash
mvn -DskipTests install
mvn -f wms-base-server/pom.xml spring-boot:run
mvn -f wms-biz-server/pom.xml spring-boot:run
```

## License

Apache License 2.0 — see [LICENSE](LICENSE).
## Contact

Questions, bug reports, cooperation and commercial licensing — reach me directly:

- Email: [itxinfei@gmail.com](mailto:itxinfei@gmail.com)
- QQ: 747011882 · QQ group: [661543188](https://qm.qq.com/cgi-bin/qm/qr?k=gNgch-wCkfUu-QbI7DZSudrax2BN7vY0)
- WeChat official account: 心飞为你飞 · scan to follow
  <img src="wechat-qr.jpg" alt="Xinfei WeChat official account QR code" width="160">
- Gitee: [gitee.com/itxinfei](https://gitee.com/itxinfei) · GitHub: [github.com/itxinfei](https://github.com/itxinfei)