package com.itxinfei.xfwms.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "iot")
public class IotProperties {
    private boolean mqttEnabled = false;
    private String brokerUrl = "tcp://192.168.20.88:1883";
    private String username = "";
    private String password = "";
    private String clientId = "wms-iot-server";
    private String influxUrl = "http://192.168.20.88:8181";
    private String influxDb = "wms_iot";
    private int heartbeatSeconds = 30;
    private int offlineMultiplier = 3;
}
