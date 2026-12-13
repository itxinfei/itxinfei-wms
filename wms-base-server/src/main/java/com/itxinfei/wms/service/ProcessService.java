package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.ProcessMapper;
import com.itxinfei.wms.entity.ProcessEntity;
import org.springframework.stereotype.Service;

@Service
public class ProcessService extends CrudServiceImpl<ProcessMapper, ProcessEntity> {
}
