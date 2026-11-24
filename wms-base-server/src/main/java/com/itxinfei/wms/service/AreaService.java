package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.AreaMapper;
import com.itxinfei.wms.entity.AreaEntity;
import org.springframework.stereotype.Service;

@Service
public class AreaService extends CrudServiceImpl<AreaMapper, AreaEntity> {
}
