package com.itxinfei.xfwms.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "ai")
public class AiProperties {
    private boolean enabled = false;
    private String provider = "ark";
    private String baseUrl = "https://ark.cn-beijing.volces.com/api/v3";
    private String apiKey = "";
    private String model = "";
    private double temperature = 0.2;
    private int timeoutSeconds = 60;
    private int maxConcurrency = 5;
}
