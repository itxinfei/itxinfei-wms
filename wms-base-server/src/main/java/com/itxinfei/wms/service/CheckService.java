package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.CheckMapper;
import com.itxinfei.wms.entity.CheckEntity;
import org.springframework.stereotype.Service;

@Service
public class CheckService extends CrudServiceImpl<CheckMapper, CheckEntity> {
}
