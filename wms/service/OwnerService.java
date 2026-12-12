package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.OwnerMapper;
import com.itxinfei.wms.entity.OwnerEntity;
import org.springframework.stereotype.Service;

@Service
public class OwnerService extends CrudServiceImpl<OwnerMapper, OwnerEntity> {
}
