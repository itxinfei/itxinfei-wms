package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.OwnerLocationMapper;
import com.itxinfei.xfwms.entity.OwnerLocationEntity;
import org.springframework.stereotype.Service;

@Service
public class OwnerLocationService extends CrudServiceImpl<OwnerLocationMapper, OwnerLocationEntity> {
}
