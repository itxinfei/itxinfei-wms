
package com.itxinfei.xfwms.service.impl;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.WarehouseMapper;
import com.itxinfei.xfwms.entity.WarehouseEntity;
import com.itxinfei.xfwms.service.WarehouseService;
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

