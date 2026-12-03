package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.TransferMapper;
import com.itxinfei.xfwms.entity.TransferEntity;
import org.springframework.stereotype.Service;

@Service
public class TransferService extends CrudServiceImpl<TransferMapper, TransferEntity> {
}
