package com.itxinfei.xfwms.common.config;

import com.itxinfei.xfwms.common.base.TextSanitizer;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.jdk.StringDeserializer;

/**
 * 所有 JSON 字符串入参统一做一次 HTML 清洗，防止备注、名称等纯文本字段被塞脚本。
 * 只处理标签和 javascript 协议，不改普通中英文、数字、标点。
 */
public class XssStringDeserializer extends StringDeserializer {

    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) throws JacksonException {
        return TextSanitizer.clean(super.deserialize(parser, context));
    }

    @Override
    public boolean isCachable() {
        return true;
    }
}
