package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.CarrierMapper;
import com.itxinfei.xfwms.entity.CarrierEntity;
import org.springframework.stereotype.Service;

@Service
public class CarrierService extends CrudServiceImpl<CarrierMapper, CarrierEntity> {
}
