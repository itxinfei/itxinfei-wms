package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.OwnerMapper;
import com.itxinfei.xfwms.entity.OwnerEntity;
import org.springframework.stereotype.Service;

@Service
public class OwnerService extends CrudServiceImpl<OwnerMapper, OwnerEntity> {
}
