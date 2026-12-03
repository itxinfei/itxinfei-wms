package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.DeviceMapper;
import com.itxinfei.xfwms.entity.DeviceEntity;
import org.springframework.stereotype.Service;

@Service
public class DeviceBizService extends CrudServiceImpl<DeviceMapper, DeviceEntity> {
}
