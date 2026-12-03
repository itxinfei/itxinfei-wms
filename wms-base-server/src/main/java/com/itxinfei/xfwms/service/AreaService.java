package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.AreaMapper;
import com.itxinfei.xfwms.entity.AreaEntity;
import org.springframework.stereotype.Service;

@Service
public class AreaService extends CrudServiceImpl<AreaMapper, AreaEntity> {
}
