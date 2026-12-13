package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.PickingMapper;
import com.itxinfei.wms.entity.PickingEntity;
import org.springframework.stereotype.Service;

@Service
public class PickingService extends CrudServiceImpl<PickingMapper, PickingEntity> {
}