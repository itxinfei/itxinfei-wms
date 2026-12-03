package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.OutboundListMapper;
import com.itxinfei.xfwms.entity.OutboundListEntity;
import org.springframework.stereotype.Service;

@Service
public class OutboundListService extends CrudServiceImpl<OutboundListMapper, OutboundListEntity> {
}