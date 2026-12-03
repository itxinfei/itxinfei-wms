package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.HandoverMapper;
import com.itxinfei.xfwms.entity.HandoverEntity;
import org.springframework.stereotype.Service;

@Service
public class HandoverService extends CrudServiceImpl<HandoverMapper, HandoverEntity> {
}