package com.itxinfei.xfwms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfwms.entity.GroundingEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface GroundingMapper extends BaseMapper<GroundingEntity> {

    /**
     * 上架数量原子累加，并把“本次上架后不超过待上架数量”作为更新条件。
     * 返回 0 表示并发请求已抢先改写，调用方应重新读取任务状态。
     */
    @Update("update wms_grounding set put_num = put_num + #{num}, " +
            "status = case when put_num + #{num} >= plan_num then 2 else 1 end, " +
            "end_time = case when put_num + #{num} >= plan_num then #{endTime} else end_time end, " +
            "version = version + 1 " +
            "where id = #{id} and status in (0, 1) and logic_del = 1 " +
            "and location_id = #{locationId} and put_num + #{num} <= plan_num")
    int addPut(@Param("id") Long id, @Param("num") int num, @Param("endTime") LocalDateTime endTime,
               @Param("locationId") Long locationId);

    /**
     * 同一上架任务只允许被分派一次，避免并发分派把库位改成最后一次提交的值。
     */
    @Update("update wms_grounding set location_id = #{locationId}, area_id = #{areaId}, " +
            "status = 1, start_time = coalesce(start_time, #{startTime}), version = version + 1 " +
            "where id = #{id} and status in (0, 1) and put_num = 0 and logic_del = 1")
    int distributeIfAssignable(@Param("id") Long id,
                               @Param("locationId") Long locationId,
                               @Param("areaId") Long areaId,
                               @Param("startTime") LocalDateTime startTime);
}
