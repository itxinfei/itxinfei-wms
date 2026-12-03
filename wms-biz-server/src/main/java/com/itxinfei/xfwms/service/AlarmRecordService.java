package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.AlarmRecordMapper;
import com.itxinfei.xfwms.entity.AlarmRecordEntity;
import org.springframework.stereotype.Service;

@Service
public class AlarmRecordService extends CrudServiceImpl<AlarmRecordMapper, AlarmRecordEntity> {
}
