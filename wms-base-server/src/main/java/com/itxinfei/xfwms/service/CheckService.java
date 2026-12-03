package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.CheckMapper;
import com.itxinfei.xfwms.entity.CheckEntity;
import org.springframework.stereotype.Service;

@Service
public class CheckService extends CrudServiceImpl<CheckMapper, CheckEntity> {
}
