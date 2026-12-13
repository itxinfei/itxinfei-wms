package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.OwnerLocationMapper;
import com.itxinfei.wms.entity.OwnerLocationEntity;
import org.springframework.stereotype.Service;

@Service
public class OwnerLocationService extends CrudServiceImpl<OwnerLocationMapper, OwnerLocationEntity> {
}
