package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.ReceiptListMapper;
import com.itxinfei.xfwms.entity.ReceiptListEntity;
import org.springframework.stereotype.Service;

@Service
public class ReceiptListService extends CrudServiceImpl<ReceiptListMapper, ReceiptListEntity> {
}
