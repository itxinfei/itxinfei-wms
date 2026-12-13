package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.CarrierMapper;
import com.itxinfei.wms.entity.CarrierEntity;
import org.springframework.stereotype.Service;

@Service
public class CarrierService extends CrudServiceImpl<CarrierMapper, CarrierEntity> {
}
