package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.LocationMapper;
import com.itxinfei.wms.entity.LocationEntity;
import org.springframework.stereotype.Service;

@Service
public class LocationService extends CrudServiceImpl<LocationMapper, LocationEntity> {
}
