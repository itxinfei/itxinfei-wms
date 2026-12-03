package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.LocationMapper;
import com.itxinfei.xfwms.entity.LocationEntity;
import org.springframework.stereotype.Service;

@Service
public class LocationService extends CrudServiceImpl<LocationMapper, LocationEntity> {
}
