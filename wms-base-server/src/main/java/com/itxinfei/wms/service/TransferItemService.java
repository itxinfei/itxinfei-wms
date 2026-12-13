package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.TransferItemMapper;
import com.itxinfei.wms.entity.TransferItemEntity;
import org.springframework.stereotype.Service;

@Service
public class TransferItemService extends CrudServiceImpl<TransferItemMapper, TransferItemEntity> {
}
