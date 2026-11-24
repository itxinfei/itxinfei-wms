package com.itheima.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itheima.wms.entity.WarehouseEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 仓库
 */
@Mapper
public interface WarehouseMapper extends BaseMapper<WarehouseEntity> {
}
