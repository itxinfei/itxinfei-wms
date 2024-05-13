58xueke.cn
package com.itheima.wms.service.impl;

import com.itheima.wms.common.service.CrudServiceImpl;
import com.itheima.wms.dao.WarehouseMapper;
import com.itheima.wms.entity.WarehouseEntity;
import com.itheima.wms.service.WarehouseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;


/**
 * <p>
 * 业务实现类
 * 仓库
 * </p>
 */
@Slf4j
@Service
public class WarehouseServiceImpl extends CrudServiceImpl<WarehouseMapper, WarehouseEntity> implements WarehouseService {

}

