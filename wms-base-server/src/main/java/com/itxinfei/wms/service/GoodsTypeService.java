package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.GoodsTypeMapper;
import com.itxinfei.wms.entity.GoodsTypeEntity;
import org.springframework.stereotype.Service;

@Service
public class GoodsTypeService extends CrudServiceImpl<GoodsTypeMapper, GoodsTypeEntity> {
}
