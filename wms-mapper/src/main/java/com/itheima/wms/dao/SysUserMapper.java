package com.itheima.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itheima.wms.entity.SysUserEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUserEntity> {
}
