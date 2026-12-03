package com.itxinfei.xfwms.config;

import com.itxinfei.xfwms.iot.InfluxService;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * InfluxDB 3 探活，接入 /actuator/health 的 influx 组件。
 */
@Component("influx")
public class InfluxHealthIndicator implements HealthIndicator {

    private final InfluxService influxService;

    public InfluxHealthIndicator(InfluxService influxService) {
        this.influxService = influxService;
    }

    @Override
    public Health health() {
        return influxService.ping()
                ? Health.up().withDetail("endpoint", "/health").build()
                : Health.down().withDetail("reason", "InfluxDB /health 不可达").build();
    }
}
