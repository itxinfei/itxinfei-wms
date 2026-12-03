package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.CheckTaskMapper;
import com.itxinfei.xfwms.entity.CheckTaskEntity;
import org.springframework.stereotype.Service;

@Service
public class CheckTaskService extends CrudServiceImpl<CheckTaskMapper, CheckTaskEntity> {
}
