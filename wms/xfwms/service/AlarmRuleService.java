package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.AlarmRuleMapper;
import com.itxinfei.wms.entity.AlarmRuleEntity;
import org.springframework.stereotype.Service;

@Service
public class AlarmRuleService extends CrudServiceImpl<AlarmRuleMapper, AlarmRuleEntity> {
}
