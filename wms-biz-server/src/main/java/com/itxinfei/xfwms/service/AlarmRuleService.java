package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.AlarmRuleMapper;
import com.itxinfei.xfwms.entity.AlarmRuleEntity;
import org.springframework.stereotype.Service;

@Service
public class AlarmRuleService extends CrudServiceImpl<AlarmRuleMapper, AlarmRuleEntity> {
}
