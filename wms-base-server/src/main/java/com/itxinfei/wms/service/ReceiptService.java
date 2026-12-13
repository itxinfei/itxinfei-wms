package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.ReceiptMapper;
import com.itxinfei.wms.entity.ReceiptEntity;
import org.springframework.stereotype.Service;

@Service
public class ReceiptService extends CrudServiceImpl<ReceiptMapper, ReceiptEntity> {
}
