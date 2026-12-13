package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.ShortageMapper;
import com.itxinfei.wms.entity.ShortageEntity;
import org.springframework.stereotype.Service;

@Service
public class ShortageService extends CrudServiceImpl<ShortageMapper, ShortageEntity> {
}
