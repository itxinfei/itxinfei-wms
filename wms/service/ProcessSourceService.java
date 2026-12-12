package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.ProcessSourceMapper;
import com.itxinfei.wms.entity.ProcessSourceEntity;
import org.springframework.stereotype.Service;

@Service
public class ProcessSourceService extends CrudServiceImpl<ProcessSourceMapper, ProcessSourceEntity> {
}
