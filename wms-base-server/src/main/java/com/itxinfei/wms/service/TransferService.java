package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.TransferMapper;
import com.itxinfei.wms.entity.TransferEntity;
import org.springframework.stereotype.Service;

@Service
public class TransferService extends CrudServiceImpl<TransferMapper, TransferEntity> {
}
