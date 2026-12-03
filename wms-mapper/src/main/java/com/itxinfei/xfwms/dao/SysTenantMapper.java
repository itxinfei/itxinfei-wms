package com.itxinfei.xfwms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfwms.entity.SysTenantEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 租户（平台级表，不参与租户过滤）
 */
@Mapper
public interface SysTenantMapper extends BaseMapper<SysTenantEntity> {
}
