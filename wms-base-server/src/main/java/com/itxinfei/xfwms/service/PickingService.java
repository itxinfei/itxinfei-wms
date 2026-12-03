package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.PickingMapper;
import com.itxinfei.xfwms.entity.PickingEntity;
import org.springframework.stereotype.Service;

@Service
public class PickingService extends CrudServiceImpl<PickingMapper, PickingEntity> {
}