package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.CheckTaskMapper;
import com.itxinfei.wms.entity.CheckTaskEntity;
import org.springframework.stereotype.Service;

@Service
public class CheckTaskService extends CrudServiceImpl<CheckTaskMapper, CheckTaskEntity> {
}
