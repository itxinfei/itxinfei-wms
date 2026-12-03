package com.itxinfei.xfwms.common.base;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 富文本兜底清洗的契约测试：危险块、事件属性、协议必须被剥掉，正常中文不能被误伤。
 */
class TextSanitizerTest {

    @Test
    void removesScriptBlockIncludingNestedPayload() {
        assertEquals("安全承运商", TextSanitizer.clean("<script>alert(1)</script>安全承运商"));
        assertEquals("前后", TextSanitizer.clean("前<SCRIPT type=\"text/javascript\">alert(1)</SCRIPT>后"));
        assertEquals("只剩文本", TextSanitizer.clean("<div>只剩<script>alert(1)</script>文本</div>"));
    }

    @Test
    void removesEventAttributesAndDangerousProtocols() {
        assertEquals(" 图片", TextSanitizer.clean("<img src=x onerror=alert(1)> 图片"));
        assertEquals("链接", TextSanitizer.clean("<a href=\"javascript:alert(1)\">链接</a>"));
        assertEquals("数据", TextSanitizer.clean("<a href=\"data:text/html;base64,PHNjcmlwdD4=\">数据</a>"));
    }

    @Test
    void keepsPlainTextAndNull() {
        assertEquals("普通备注 1+1=2", TextSanitizer.clean("普通备注 1+1=2"));
        assertNull(TextSanitizer.clean(null));
        assertEquals("", TextSanitizer.clean(""));
    }
}
