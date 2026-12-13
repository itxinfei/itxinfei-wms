package com.itxinfei.wms.service;

import com.itxinfei.wms.common.service.CrudServiceImpl;
import com.itxinfei.wms.dao.CheckListMapper;
import com.itxinfei.wms.entity.CheckListEntity;
import org.springframework.stereotype.Service;

@Service
public class CheckListService extends CrudServiceImpl<CheckListMapper, CheckListEntity> {
}
