package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.ReceiptListMapper;
import com.itxinfei.wms.entity.ReceiptListEntity;
import org.springframework.stereotype.Service;

@Service
public class ReceiptListService extends CrudServiceImpl<ReceiptListMapper, ReceiptListEntity> {
}
