package com.itxinfei.xfwms.common.base;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 审计日志脱敏契约：手机号、密码类参数、Bearer token 不得明文落日志。
 */
class SensitiveMaskTest {

    @Test
    void masksPhoneMiddleFourDigits() {
        assertEquals("登录 138****1234", SensitiveMask.text("登录 13812341234"));
        assertEquals("138****1234/139****0000", SensitiveMask.text("13812341234/13900000000"));
        assertEquals("订单 202611250001", SensitiveMask.text("订单 202611250001"));
    }

    @Test
    void masksSecretParameters() {
        assertEquals("pwd=***&page=1", SensitiveMask.text("pwd=123456&page=1"));
        assertEquals("PASSWORD=***", SensitiveMask.text("PASSWORD=abc123"));
        assertEquals("api_key=***&token=***", SensitiveMask.text("api_key=k-1&token=t-2"));
    }

    @Test
    void masksBearerToken() {
        assertEquals("Authorization: Bearer ***", SensitiveMask.text("Authorization: Bearer eyJhbGciOi.abc-1"));
        assertEquals("bearer ***", SensitiveMask.text("bearer abcDEF_123"));
    }

    @Test
    void keepsNullAndEmpty() {
        assertNull(SensitiveMask.text(null));
        assertEquals("", SensitiveMask.text(""));
        assertEquals("无敏感信息", SensitiveMask.text("无敏感信息"));
    }
}
