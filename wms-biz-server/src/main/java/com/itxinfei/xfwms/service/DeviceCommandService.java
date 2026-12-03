package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.DeviceCommandMapper;
import com.itxinfei.xfwms.entity.DeviceCommandEntity;
import org.springframework.stereotype.Service;

@Service
public class DeviceCommandService extends CrudServiceImpl<DeviceCommandMapper, DeviceCommandEntity> {
}
