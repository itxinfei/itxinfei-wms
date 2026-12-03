package com.itxinfei.xfwms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfwms.entity.IncreaseDecreaseEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface IncreaseDecreaseMapper extends BaseMapper<IncreaseDecreaseEntity> {

    /**
     * 只有待审核状态能执行库存调整；返回 0 表示并发请求已审核过。
     */
    @Update("update wms_increase_decrease set status = 2, approver = #{approver}, " +
            "approve_time = #{approveTime}, version = version + 1 " +
            "where id = #{id} and status = 1 and logic_del = 1")
    int approveIfPending(@Param("id") Long id,
                         @Param("approver") String approver,
                         @Param("approveTime") LocalDateTime approveTime);
}
