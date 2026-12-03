package com.itxinfei.xfwms.common.config;

import com.itxinfei.xfwms.common.base.TextSanitizer;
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
 * 两个服务共用的 Jackson 配置：
 * 1. 雪花 ID 超过 JS Number 安全范围，统一序列化为字符串，避免前端精度丢失；
 * 2. 时间统一 yyyy-MM-dd HH:mm:ss，兼容 Element Plus 与 PDA 的入参格式；
 * 3. 纯文本入参统一清洗 HTML，避免名称/备注被塞脚本。
 */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Bean
    public JsonMapperBuilderCustomizer wmsJacksonCustomizer() {
        return builder -> {
            SimpleModule module = new SimpleModule("wms-jackson");
            module.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(DATE_TIME));
            module.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(DATE_TIME));
            module.addSerializer(Long.class, ToStringSerializer.instance);
            module.addSerializer(Long.TYPE, ToStringSerializer.instance);
            module.addDeserializer(String.class, new XssStringDeserializer());
            builder.addModule(module);
        };
    }
}
