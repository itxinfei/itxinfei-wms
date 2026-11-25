package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.AlarmRecordMapper;
import com.itxinfei.wms.entity.AlarmRecordEntity;
import org.springframework.stereotype.Service;

@Service
public class AlarmRecordService extends CrudServiceImpl<AlarmRecordMapper, AlarmRecordEntity> {
}
