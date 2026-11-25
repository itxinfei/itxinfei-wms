package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.StockMapper;
import com.itxinfei.wms.entity.StockEntity;
import org.springframework.stereotype.Service;

@Service
public class StockService extends CrudServiceImpl<StockMapper, StockEntity> {
}