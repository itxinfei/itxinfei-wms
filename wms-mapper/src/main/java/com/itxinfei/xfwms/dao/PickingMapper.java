package com.itxinfei.xfwms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfwms.entity.PickingEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Mapper
public interface PickingMapper extends BaseMapper<PickingEntity> {

    @Update("update wms_picking set status = 2, real_num = #{realNum}, difference_num = #{differenceNum}, " +
            "completion_time = #{completionTime}, version = version + 1 " +
            "where id = #{id} and status in (0, 1) and logic_del = 1")
    int completeIfRunning(@Param("id") Long id,
                          @Param("realNum") BigDecimal realNum,
                          @Param("differenceNum") BigDecimal differenceNum,
                          @Param("completionTime") LocalDateTime completionTime);
}
