package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.DeviceCommandMapper;
import com.itxinfei.wms.entity.DeviceCommandEntity;
import org.springframework.stereotype.Service;

@Service
public class DeviceCommandService extends CrudServiceImpl<DeviceCommandMapper, DeviceCommandEntity> {
}
