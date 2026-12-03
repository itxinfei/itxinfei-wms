package com.itxinfei.xfwms.config;

import com.itxinfei.xfwms.iot.MqttIngestClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * MQTT 采集探活。iot.mqtt-enabled=false 时组件存在但标记为未启用，
 * 避免 IOT 降级模式下整机健康检查被判 DOWN。
 */
@Component("mqtt")
public class MqttHealthIndicator implements HealthIndicator {

    private final ObjectProvider<MqttIngestClient> clientProvider;

    public MqttHealthIndicator(ObjectProvider<MqttIngestClient> clientProvider) {
        this.clientProvider = clientProvider;
    }

    @Override
    public Health health() {
        MqttIngestClient client = clientProvider.getIfAvailable();
        if (client == null) {
            return Health.up()
                    .withDetail("enabled", false)
                    .withDetail("reason", "iot.mqtt-enabled=false，采集已降级")
                    .build();
        }
        return client.isConnected()
                ? Health.up().withDetail("enabled", true).build()
                : Health.down().withDetail("enabled", true).withDetail("reason", "MQTT 未连接").build();
    }
}
