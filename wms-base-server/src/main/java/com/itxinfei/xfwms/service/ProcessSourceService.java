package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.ProcessSourceMapper;
import com.itxinfei.xfwms.entity.ProcessSourceEntity;
import org.springframework.stereotype.Service;

@Service
public class ProcessSourceService extends CrudServiceImpl<ProcessSourceMapper, ProcessSourceEntity> {
}
