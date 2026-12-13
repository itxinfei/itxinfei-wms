package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.ReceivingMapper;
import com.itxinfei.wms.entity.ReceivingEntity;
import org.springframework.stereotype.Service;

@Service
public class ReceivingService extends CrudServiceImpl<ReceivingMapper, ReceivingEntity> {
}
