package com.itxinfei.wms.iot;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.itxinfei.wms.config.IotProperties;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@ConditionalOnProperty(name = "iot.mqtt-enabled", havingValue = "true")
public class MqttIngestClient {

    private final IotProperties properties;
    private final IotIngestService ingestService;
    private MqttClient client;

    public MqttIngestClient(IotProperties properties, IotIngestService ingestService) {
        this.properties = properties;
        this.ingestService = ingestService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        try {
            client = new MqttClient(properties.getBrokerUrl(),
                    properties.getClientId() + "-" + UUID.randomUUID().toString().substring(0, 8));
            MqttConnectOptions options = new MqttConnectOptions();
            options.setAutomaticReconnect(true);
            options.setCleanSession(true);
            options.setConnectionTimeout(10);
            options.setKeepAliveInterval(30);
            if (properties.getUsername() != null && !properties.getUsername().isBlank()) {
                options.setUserName(properties.getUsername());
                options.setPassword(properties.getPassword() == null ? new char[0] : properties.getPassword().toCharArray());
            }
            client.setCallback(new MqttCallbackExtended() {
                @Override
                public void connectComplete(boolean reconnect, String serverURI) {
                    subscribe();
                }

                @Override
                public void connectionLost(Throwable cause) {
                    log.warn("MQTT 连接断开: {}", cause == null ? "" : cause.getMessage());
                }

                @Override
                public void messageArrived(String topic, MqttMessage message) {
                    handle(topic, new String(message.getPayload()));
                }

                @Override
                public void deliveryComplete(IMqttDeliveryToken token) {
                }
            });
            client.connect(options);
            log.info("MQTT 已连接 {}，订阅 wms/+/+/+/telemetry、wms/+/+/status", properties.getBrokerUrl());
        } catch (Exception e) {
            log.error("MQTT 连接失败，IOT 采集降级为 HTTP 模拟入口: {}", e.getMessage());
        }
    }

    private void subscribe() {
        try {
            client.subscribe("wms/+/+/+/telemetry", 1);
            client.subscribe("wms/+/+/status", 1);
            client.subscribe("wms/+/+/event", 1);
        } catch (Exception e) {
            log.warn("MQTT 订阅失败: {}", e.getMessage());
        }
    }

    private void handle(String topic, String payload) {
        try {
            String[] parts = topic.split("/");
            if (parts.length < 4) {
                return;
            }
            Long tenantId = Long.valueOf(parts[1]);
            String kind = parts[parts.length - 1];
            String deviceCode;
            if ("telemetry".equals(kind) && parts.length >= 5) {
                deviceCode = parts[3];
            } else {
                deviceCode = parts[2];
            }
            JSONObject json = JSONUtil.parseObj(payload);
            if ("status".equals(kind)) {
                ingestService.updateStatus(tenantId, deviceCode, payload);
                return;
            }
            JSONObject metricsNode = json.getJSONObject("metrics");
            if (metricsNode == null) {
                return;
            }
            Map<String, Double> metrics = new LinkedHashMap<>();
            for (String key : metricsNode.keySet()) {
                Object value = metricsNode.get(key);
                if (value instanceof Number number) {
                    metrics.put(key, number.doubleValue());
                }
            }
            long seq = json.getLong("seq", 0L);
            long ts = json.getLong("ts", System.currentTimeMillis());
            ingestService.ingest(tenantId, deviceCode, metrics, seq, ts);
        } catch (Exception e) {
            log.warn("MQTT 报文处理失败 topic={}: {}", topic, e.getMessage());
        }
    }

    public boolean isConnected() {
        return client != null && client.isConnected();
    }

    @PreDestroy
    public void stop() {
        try {
            if (client != null && client.isConnected()) {
                client.disconnect();
            }
            if (client != null) {
                client.close();
            }
        } catch (Exception ignored) {
        }
    }
}
