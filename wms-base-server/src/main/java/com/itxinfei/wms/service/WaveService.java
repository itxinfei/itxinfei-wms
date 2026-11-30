package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.WaveMapper;
import com.itxinfei.wms.entity.WaveEntity;
import org.springframework.stereotype.Service;

@Service
public class WaveService extends CrudServiceImpl<WaveMapper, WaveEntity> {
}
