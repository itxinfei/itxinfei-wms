
package com.itxinfei.wms.service.impl;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.WarehouseMapper;
import com.itxinfei.wms.entity.WarehouseEntity;
import com.itxinfei.wms.service.WarehouseService;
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

