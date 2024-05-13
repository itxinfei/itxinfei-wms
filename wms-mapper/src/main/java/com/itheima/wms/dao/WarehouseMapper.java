58xueke.cn
package com.itheima.wms.dao;

import java.time.LocalDateTime;
import java.util.List;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itheima.wms.datasource.WmsMybatisPlusCache;
import com.itheima.wms.entity.WarehouseEntity;

import org.apache.ibatis.annotations.CacheNamespace;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

/**
 * <p>
 * Mapper 接口
 * 仓库
 * </p>
 */
@Repository
@CacheNamespace(implementation = WmsMybatisPlusCache.class, eviction = WmsMybatisPlusCache.class)
public interface WarehouseMapper extends BaseMapper<WarehouseEntity> {

}
