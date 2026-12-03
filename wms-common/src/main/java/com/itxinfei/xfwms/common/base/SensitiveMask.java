package com.itxinfei.xfwms.common.base;

import java.util.regex.Pattern;

/** 日志/审计脱敏：手机号中间四位、密码类参数、token 类参数。 */
public final class SensitiveMask {

    private static final Pattern PHONE = Pattern.compile("(1[3-9]\\d)\\d{4}(\\d{4})");
    private static final Pattern SECRET_PARAM = Pattern.compile(
            "(?i)(password|pwd|passwd|token|secret|api[_-]?key)=([^&\\s]+)");
    private static final Pattern BEARER = Pattern.compile("(?i)(Bearer\\s+)[A-Za-z0-9._-]+");

    private SensitiveMask() {
    }

    public static String text(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        String result = PHONE.matcher(value).replaceAll("$1****$2");
        result = SECRET_PARAM.matcher(result).replaceAll("$1=***");
        return BEARER.matcher(result).replaceAll("$1***");
    }
}
