package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.ReceiptMapper;
import com.itxinfei.xfwms.entity.ReceiptEntity;
import org.springframework.stereotype.Service;

@Service
public class ReceiptService extends CrudServiceImpl<ReceiptMapper, ReceiptEntity> {
}
