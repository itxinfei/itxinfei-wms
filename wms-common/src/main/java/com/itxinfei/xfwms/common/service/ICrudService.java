
package com.itxinfei.xfwms.common.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;

import java.util.List;
import java.util.Map;

public interface ICrudService<T> extends IService<T> {
    <E extends IPage<T>> E page(E page, Map data);

    List<T> list(Map data);

    T getOne(String column, Object value);
}
