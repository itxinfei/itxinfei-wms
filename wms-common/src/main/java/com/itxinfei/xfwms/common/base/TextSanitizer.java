package com.itxinfei.xfwms.common.base;

import java.util.regex.Pattern;

/**
 * 轻量富文本清洗。系统里没有富文本编辑器，备注、名称等字段按纯文本处理：
 * 去掉脚本/样式/内嵌页面标签、事件属性和 javascript 协议，再剥掉剩余 HTML 标签。
 * 只做输入侧兜底，前端输出仍走 Vue 默认转义。
 */
public final class TextSanitizer {

    private static final Pattern DANGEROUS_BLOCK = Pattern.compile(
            "<(script|style|iframe|object|embed|svg|math|link|meta)[^>]*>.*?</\\1>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern EVENT_ATTR = Pattern.compile(
            "\\son\\w+\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern JS_PROTOCOL = Pattern.compile(
            "(javascript|data:text/html)\\s*:", Pattern.CASE_INSENSITIVE);
    private static final Pattern TAG = Pattern.compile("<[^>]*>", Pattern.DOTALL);

    private TextSanitizer() {
    }

    public static String clean(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        String result = value;
        for (int i = 0; i < 3; i++) {
            String next = DANGEROUS_BLOCK.matcher(result).replaceAll("");
            next = EVENT_ATTR.matcher(next).replaceAll(" ");
            next = JS_PROTOCOL.matcher(next).replaceAll("");
            next = TAG.matcher(next).replaceAll("");
            if (next.equals(result)) {
                break;
            }
            result = next;
        }
        return result;
    }
}
