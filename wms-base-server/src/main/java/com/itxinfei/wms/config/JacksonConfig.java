package com.itxinfei.wms.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ext.javatime.deser.LocalDateTimeDeserializer;
import tools.jackson.databind.ext.javatime.ser.LocalDateTimeSerializer;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Jackson 3（Boot 4 默认）时间格式：前后端统一 yyyy-MM-dd HH:mm:ss。
 * 不配置时 Jackson 3 只认 ISO 的 "T" 分隔格式，前端 Element Plus 传空格格式会 400。
 */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Bean
    public JsonMapperBuilderCustomizer wmsDateTimeCustomizer() {
        return builder -> {
            SimpleModule module = new SimpleModule("wms-datetime");
            module.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(DATE_TIME));
            module.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(DATE_TIME));
            // 雪花 ID 超过 JS Number 安全范围，统一序列化为字符串，避免 PDA/前端精度丢失。
            module.addSerializer(Long.class, ToStringSerializer.instance);
            module.addSerializer(Long.TYPE, ToStringSerializer.instance);
            // 纯文本字段统一去 HTML 标签，避免备注/名称存脚本；前端仍按文本渲染
            module.addDeserializer(String.class, new XssStringDeserializer());
            builder.addModule(module);
        };
    }
}
