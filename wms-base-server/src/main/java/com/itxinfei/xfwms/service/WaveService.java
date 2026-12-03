package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.WaveMapper;
import com.itxinfei.xfwms.entity.WaveEntity;
import org.springframework.stereotype.Service;

@Service
public class WaveService extends CrudServiceImpl<WaveMapper, WaveEntity> {
}
