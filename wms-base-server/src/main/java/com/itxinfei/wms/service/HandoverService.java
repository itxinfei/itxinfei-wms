package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.HandoverMapper;
import com.itxinfei.wms.entity.HandoverEntity;
import org.springframework.stereotype.Service;

@Service
public class HandoverService extends CrudServiceImpl<HandoverMapper, HandoverEntity> {
}