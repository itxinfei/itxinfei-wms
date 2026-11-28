# IOT 设备模拟器

用于没有真实硬件时验证 MQTT 链路：遥测上报 → 后端入库/报警，以及管理端下发指令 → 设备回执。

## 前置

- EMQX 已启动：`192.168.20.88:1883`
- Python 3 与 `paho-mqtt`：`pip install paho-mqtt`
- 后端以 `IOT_MQTT_ENABLED=true` 启动
- 设备已存在于 `wms_device`，并知道租户 ID

## 用法

```bash
# 持续上报 ENV-0001，温度 9.5℃
python tools/iot/device-simulator.py --device-code ENV-0001 --temp 9.5

# 只上报 5 条，每 2 秒一条
python tools/iot/device-simulator.py --device-code ENV-0001 --count 5 --interval 2

# 指定 topic 中的设备类型（默认 ENV_SENSOR）
python tools/iot/device-simulator.py --device-code ENV-0001 --device-type ENV_SENSOR

# 模拟设备回执失败
python tools/iot/device-simulator.py --device-code ENV-0001 --ack-fail
```

模拟器连接后会：

1. 向 `wms/{tenantId}/{deviceCode}/status` 发布 retained `online`
2. 向 `wms/{tenantId}/{deviceType}/{deviceCode}/telemetry` 发布 `seq`、`ts`、`metrics`
3. 订阅 `wms/{tenantId}/{deviceCode}/cmd`
4. 收到指令后向 `wms/{tenantId}/{deviceCode}/cmd/ack` 回执，带 `cmdId`、`status`、`message`

退出时发布 retained `offline`；进程被强杀时由 MQTT Last Will 发 `offline`。
