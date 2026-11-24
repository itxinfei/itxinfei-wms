package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.GoodsMapper;
import com.itxinfei.wms.entity.GoodsEntity;
import org.springframework.stereotype.Service;

@Service
public class GoodsService extends CrudServiceImpl<GoodsMapper, GoodsEntity> {
}
