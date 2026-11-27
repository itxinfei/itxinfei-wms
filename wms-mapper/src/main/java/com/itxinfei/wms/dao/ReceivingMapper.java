package com.itxinfei.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.wms.entity.ReceivingEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface ReceivingMapper extends BaseMapper<ReceivingEntity> {

    /**
     * 只有待分配/收货中的任务能完成；返回 0 表示并发请求已被处理过或状态非法。
     */
    @Update("update wms_receiving set status = 2, end_time = #{endTime}, version = version + 1 " +
            "where id = #{id} and status in (0, 1) and logic_del = 1")
    int completeIfRunning(@Param("id") Long id, @Param("endTime") LocalDateTime endTime);

    /**
     * 收货数量原子累加；任务从待分配自动进入收货中。
     */
    @Update("update wms_receiving set received_num = received_num + #{num}, " +
            "status = case when status = 0 then 1 else status end, version = version + 1 " +
            "where id = #{id} and status in (0, 1) and logic_del = 1")
    int addReceivedNum(@Param("id") Long id, @Param("num") int num);
}
