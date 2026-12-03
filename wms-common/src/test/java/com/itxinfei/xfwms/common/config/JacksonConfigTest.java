package com.itxinfei.xfwms.common.config;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 前后端共享序列化契约：雪花 ID 不能按 JSON number 下发，否则 JS 会丢精度。
 */
class JacksonConfigTest {

    private JsonMapper mapper() {
        JsonMapper.Builder builder = JsonMapper.builder();
        new JacksonConfig().wmsJacksonCustomizer().customize(builder);
        return builder.build();
    }

    @Test
    void snowflakeIdIsSerializedAsString() {
        String json = mapper().writeValueAsString(Map.of("id", 900000000000000101L));
        assertEquals("{\"id\":\"900000000000000101\"}", json);
    }

    @Test
    void localDateTimeUsesMinuteSecondFormat() {
        String json = mapper().writeValueAsString(Map.of("time", LocalDateTime.of(2026, 11, 27, 20, 15, 0)));
        assertEquals("{\"time\":\"2026-11-27 20:15:00\"}", json);
    }
}
