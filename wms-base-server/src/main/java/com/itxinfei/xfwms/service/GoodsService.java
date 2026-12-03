package com.itxinfei.xfwms.service;

import com.itxinfei.xfwms.common.service.CrudServiceImpl;
import com.itxinfei.xfwms.dao.GoodsMapper;
import com.itxinfei.xfwms.entity.GoodsEntity;
import org.springframework.stereotype.Service;

@Service
public class GoodsService extends CrudServiceImpl<GoodsMapper, GoodsEntity> {
}
