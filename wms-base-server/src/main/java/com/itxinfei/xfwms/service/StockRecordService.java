package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.StockRecordMapper;
import com.itxinfei.xfwms.entity.StockRecordEntity;
import org.springframework.stereotype.Service;

@Service
public class StockRecordService extends CrudServiceImpl<StockRecordMapper, StockRecordEntity> {
}