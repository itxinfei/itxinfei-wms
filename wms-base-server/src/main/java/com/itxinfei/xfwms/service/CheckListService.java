package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.CheckListMapper;
import com.itxinfei.xfwms.entity.CheckListEntity;
import org.springframework.stereotype.Service;

@Service
public class CheckListService extends CrudServiceImpl<CheckListMapper, CheckListEntity> {
}
