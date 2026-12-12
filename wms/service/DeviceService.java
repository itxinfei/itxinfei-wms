package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.DeviceMapper;
import com.itxinfei.wms.entity.DeviceEntity;
import org.springframework.stereotype.Service;

@Service
public class DeviceService extends CrudServiceImpl<DeviceMapper, DeviceEntity> {
}
