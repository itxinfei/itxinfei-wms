package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.OutboundListMapper;
import com.itxinfei.wms.entity.OutboundListEntity;
import org.springframework.stereotype.Service;

@Service
public class OutboundListService extends CrudServiceImpl<OutboundListMapper, OutboundListEntity> {
}