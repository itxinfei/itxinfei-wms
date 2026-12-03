package com.itxinfei.xfwms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfwms.entity.HandoverEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface HandoverMapper extends BaseMapper<HandoverEntity> {

    /**
     * 只有待分配/交接中的任务能执行扣减；返回 0 表示并发请求已处理过。
     */
    @Update("update wms_handover set status = 2, completion_time = #{completionTime}, version = version + 1 " +
            "where id = #{id} and status in (0, 1) and logic_del = 1")
    int completeIfRunning(@Param("id") Long id, @Param("completionTime") LocalDateTime completionTime);
}
