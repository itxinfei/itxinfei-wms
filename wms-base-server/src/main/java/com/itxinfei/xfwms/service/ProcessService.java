package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.ProcessMapper;
import com.itxinfei.xfwms.entity.ProcessEntity;
import org.springframework.stereotype.Service;

@Service
public class ProcessService extends CrudServiceImpl<ProcessMapper, ProcessEntity> {
}
