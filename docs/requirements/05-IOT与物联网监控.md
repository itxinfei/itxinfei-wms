# 05 IOT 与物联网监控

> 两件事：**设备数据进得来**（MQTT → InfluxDB），**异常出得去**（报警引擎 → 站内/大屏）。WMS 侧只关心「设备状态」和「环境是否合规」，不做工业级组态。

## 一、拓扑与组件

```
设备/PDA/传感器 ──MQTT(QoS1)──> EMQX 6.3.0 ──订阅──> wms-biz-server(iot 模块)
                                                      ├── 遥测 → InfluxDB 3.12.1 Core（database: wms_iot）
                                                      ├── 状态 → MySQL（device 表，在线/离线）
                                                      └── 规则 → 报警引擎 → alarm_record + 通知
管理端/大屏 ←── HTTP/SSE ── wms-biz-server
```

| 组件 | 选型 | 部署 | 说明 |
| --- | --- | --- | --- |
| Broker | **EMQX 6.3.0** | Docker `emqx/emqx:6.3.0`（compose profile `emqx`），1883 / 8883 / 18083 | 2026-11-28 已启动，单节点社区许可，控制台 admin/123456 |
| 客户端 | Eclipse Paho Java 客户端（MQTT 3.1.1，QoS1） | 同 biz-server 进程，`MqttIngestClient` | 断线自动重连；MQTT5 特性 P2 再评估 |
| 时序库 | **InfluxDB 3.12.1 Core** | Docker，HTTP 8181，无认证（开发期） | 使用 SQL 查询，line protocol 写入，不再使用 Flux |
| 可视化 | 管理端自绘 SVG | — | 设备详情 1h/24h/7d 曲线；大屏走 `/home` 同级接口 |

开发期 `iot.mqtt-enabled=false` 时必须能正常启动，IOT 模块整体降级为「仅管理页面可用」；本轮联调时已设 `IOT_MQTT_ENABLED=true`。

## 二、设备模型与生命周期

`wms_device` 表字段：

| 字段 | 说明 |
| --- | --- |
| `device_code` | 设备编码，租户内唯一，同时是 MQTT clientId 前缀 |
| `device_type` | `ENV_SENSOR`（温湿度）、`PDA`、`GATEWAY`、`PRINTER`、`CAMERA`、`OTHER` |
| `warehouse_id` / `area_id` / `location_id` | 绑定位置，环境类设备必须绑到库区 |
| `protocol` | `MQTT` |
| `secret` | 设备接入密钥（一机一密，MQTT 用户名密码认证） |
| `status` | 1 在线 / 0 离线 / 2 停用 / 3 报修 |
| `last_heartbeat` / `firmware` / `remark` | |

生命周期：注册（后台录入，生成 secret）→ 绑定位置 → 首次连接（上线）→ 心跳维持 → 连续 3 个心跳周期（默认 30s×3）无消息判离线 → 停用/报修/退役（退役后 Topic 拒绝）。

PDA 作为设备也要登记：登录时带 `deviceCode`，上线状态进设备列表，便于「哪台手持机离线了」这类排查。

## 三、Topic 与报文规范

| 方向 | Topic | QoS | 说明 |
| --- | --- | --- | --- |
| 上行 遥测 | `wms/{tenantId}/{deviceType}/{deviceCode}/telemetry` | 1 | 周期上报 |
| 上行 状态 | `wms/{tenantId}/{deviceCode}/status` | 1，retained | `online/offline/error` |
| 上行 事件 | `wms/{tenantId}/{deviceCode}/event` | 1 | 扫码、告警、故障码 |
| 下行 指令 | `wms/{tenantId}/{deviceCode}/cmd` | 1 | 重启、校准、取配置 |
| 下行 应答 | `wms/{tenantId}/{deviceCode}/cmd/ack` | 1 | 指令结果 |

上行报文（UTF-8 JSON，字段短名，控制流量）：

```json
{
  "ts": 1763961600000,
  "seq": 10231,
  "metrics": {
    "temp": 22.6,
    "hum": 55.2,
    "battery": 87,
    "rssi": -62
  }
}
```

约束：

1. `tenantId` 必须是数字，Broker 侧用 ACL 限制每台设备只能发自己前缀的 Topic。
2. 单条报文 ≤ 4KB；上报频率默认 60s，环境类可 30s，事件类即时。
3. 服务端校验 `deviceCode` 与 secret 匹配、租户未停用，否则丢弃并计数（进 `iot_reject_log`，不落 InfluxDB）。
4. 设备断网恢复后补传：允许 `ts` 早于当前时间 ≤24 小时，用原始 `ts` 写入，不覆盖新数据。

## 四、InfluxDB 存储模型

| 项 | 设计 |
| --- | --- |
| bucket | `wms_iot` |
| measurement | `device_metric` |
| tag | `tenant_id`、`device_id`（数字）、`device_type`、`metric`（temp/hum/battery/rssi）、`unit` |
| field | `value`(float)、`seq`(long) |
| timestamp | 设备 `ts`（毫秒） |
| 保留策略 | raw 30 天；降采样任务 `downsample_1h`：1 小时均值写入 `device_metric_1h`，保留 13 个月 |
| 写入方式 | 批量缓冲（100 条或 1 秒刷一次），异步线程池，失败重试 3 次后落本地文件补写 |

查询接口：

| 接口 | 说明 |
| --- | --- |
| `GET /iot/device/page`、`/iot/device/{id}`、POST/PUT/DELETE | 设备管理 |
| `GET /iot/device/{id}/metrics?metric=temp&from=&to=&step=` | 曲线数据（降采样到 ≤500 点给前端） |
| `GET /iot/device/{id}/status` | 当前状态、最近心跳、固件 |
| `GET /iot/alarm/page`、`/iot/alarm/ack`、`/iot/alarm/close` | 报警 |
| `GET /iot/alarm/rule`、POST/PUT/DELETE | 规则配置 |
| `GET /iot/device/{id}/commands` | 指令记录（最近 20 条） |
| `POST /iot/device/{id}/command` | 下发重启/校准/取配置；MQTT 关闭时记 `SKIPPED`，不伪造发送 |
| `GET /iot/overview` | 在线率、今日上报量、活跃报警、Top 异常设备 |

## 五、报警引擎

规则表 `wms_alarm_rule`：

| 字段 | 说明 |
| --- | --- |
| `name`、`device_type`、`warehouse_id`、`area_id` | 作用范围 |
| `metric`、`operator`（gt/lt/eq/ne）、`threshold` | 触发条件 |
| `duration_sec` | 持续时长（连续 N 秒满足才触发，避免抖动） |
| `level` | P1（安全/冷链）/ P2（业务影响）/ P3（提示） |
| `dedup_minutes` | 去重窗口，默认 5 分钟（同设备同规则） |
| `notify_channels` | `station`（站内）、`mq`、`sms`(P2) |
| `enabled` | 开关 |

报警记录 `wms_alarm_record` 状态机：

```
触发(TRIGGERED) → 已确认(ACKED) → 已恢复(RECOVERED) → 已关闭(CLOSED)
                              └── 关闭(误报，需填原因) ──> CLOSED
```

要点：

1. 冷链库区温度 > 8℃ 持续 10 分钟 → P1，同时标记该库区库存「环境异常」。
2. 设备离线 > 3 个心跳周期 → P2，自动生成「检查设备」待办。
3. 恢复判断用同一规则取反，恢复时必须有数据支撑（不能靠超时猜）。
4. 报警自动关闭条件：设备退役、规则删除、租户停用。
5. 报警必须落 MySQL（不用 InfluxDB 存业务状态），供列表、大屏、审计查询。

## 六、页面与联动

| 页面 | 内容 |
| --- | --- |
| 设备管理 | 列表（编码/类型/位置/状态/最近心跳）、新增、批量导入 secret、下发指令 |
| 设备详情 | 状态卡 + 指标曲线（时段切换 1h/24h/7d）+ 报警历史 + 指令记录 |
| 报警中心 | 列表按级别/状态筛选、确认、关闭（填原因）、导出 |
| 监控大屏 | 在线率环形图、上报量趋势、活跃报警、库区环境热力图 |
| 联动 | ①库区环境异常 → 库存页标红 ②设备离线 → 待办 ③报警 P1 → 首页横幅 |

## 七、验收

- [ ] 模拟器 100 台设备 × 10 指标 × 1 条/秒（1000 points/s）持续 10 分钟：写入无丢失（抽样 seq 连续），服务 CPU 峰值 <40%。
- [ ] 曲线查询（24 小时、降采样到 300 点）P95 < 200ms。
- [ ] 设备断网 30 分钟后恢复：补传数据用原始 `ts` 正确落库，不产生重复点（`seq`+`ts` 去重）。
- [ ] 温度越界：从上报到 `alarm_record` 落库 ≤2 秒；5 分钟内同类报警只产生 1 条。
- [ ] 停用设备继续发消息：Broker 拒绝连接，服务端计数 +1，不落时序库。
- [ ] `mqtt.enabled=false`：应用正常启动，设备页只读、报警页为空，不报错。

## 八、2026-11-28 真实链路联调

EMQX 6.3.0 已启动，`1883` 监听；后端以 `IOT_MQTT_ENABLED=true` 启动，`/actuator/health/mqtt` 返回 `UP`。临时用 `tools/iot/device-simulator.py` 模拟 ENV-0001：

| 环节 | 实测 |
| --- | --- |
| 状态上行 | `wms/{tenantId}/{deviceCode}/status` 发 `online`，设备状态 1、最近心跳更新；退出发 `offline`，状态回 0 |
| 遥测上行 | `wms/{tenantId}/{deviceType}/{deviceCode}/telemetry` 连发 6 条，Influx `device_metric` 写入 6 个 temp 点 |
| 报警触发 | 临时规则“链路验证-温度超8℃”，12℃ 触发 `TRIGGERED` 并落 `wms_alarm_record` |
| 报警恢复 | 降到 6℃ 后同一条记录转 `RECOVERED`，恢复时间有真实数据支撑 |
| 指令下行 | 管理端下发 `restart`，模拟器收到 `cmd` 后回 `cmd/ack`，记录从 `SENT` 变 `ACKED`，回执原文落库 |
| 页面 | 设备详情 1h 曲线显示 12℃ 峰值与恢复段；指令记录显示“已回执”；1440/390 抽屉无横向溢出，0 控制台错误 |

限制：当前仍是单设备模拟，未接真实硬件、未配 EMQX ACL/一机一密；100 台压测、断网 30 分钟补传仍未做。
