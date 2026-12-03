package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.ShortageMapper;
import com.itxinfei.xfwms.entity.ShortageEntity;
import org.springframework.stereotype.Service;

@Service
public class ShortageService extends CrudServiceImpl<ShortageMapper, ShortageEntity> {
}
