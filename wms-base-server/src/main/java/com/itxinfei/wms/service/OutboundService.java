package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.OutboundMapper;
import com.itxinfei.wms.entity.OutboundEntity;
import org.springframework.stereotype.Service;

@Service
public class OutboundService extends CrudServiceImpl<OutboundMapper, OutboundEntity> {
}