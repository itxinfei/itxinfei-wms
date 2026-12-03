package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.OutboundMapper;
import com.itxinfei.xfwms.entity.OutboundEntity;
import org.springframework.stereotype.Service;

@Service
public class OutboundService extends CrudServiceImpl<OutboundMapper, OutboundEntity> {
}