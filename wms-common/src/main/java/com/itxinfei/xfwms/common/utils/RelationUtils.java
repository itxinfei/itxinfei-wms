package com.itxinfei.xfwms.common.utils;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfwms.common.base.BizException;
import io.swagger.v3.oas.annotations.media.Schema;

import java.io.Serializable;
import java.util.List;

/**
 * 删除前关联校验。被引用时抛业务异常，提示被哪张表占用。
 */
public class RelationUtils {

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void checkRelation(Serializable id, String column, List<Class> mappers) {
        QueryWrapper wrapper = new QueryWrapper();
        wrapper.eq(column, id);
        wrapper.last("limit 1");
        for (Class mapperClass : mappers) {
            BaseMapper mapper = (BaseMapper) SpringUtils.getBean(mapperClass);
            Object entity = mapper.selectOne(wrapper);
            if (entity != null) {
                Schema schema = entity.getClass().getAnnotation(Schema.class);
                String name = schema == null ? "数据" : schema.description();
                throw new BizException(name + "占用，无法删除");
            }
        }
    }
}
