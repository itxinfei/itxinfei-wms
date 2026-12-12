package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.StockRecordMapper;
import com.itxinfei.wms.entity.StockRecordEntity;
import org.springframework.stereotype.Service;

@Service
public class StockRecordService extends CrudServiceImpl<StockRecordMapper, StockRecordEntity> {
}