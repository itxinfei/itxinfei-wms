package com.itxinfei.xfwms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.itxinfei.xfwms.entity.ReceivingEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface ReceivingMapper extends BaseMapper<ReceivingEntity> {

    /**
     * 锁定收货任务，保证并发完成时后到的请求能看到已提交状态。
     */
    @Select("select * from wms_receiving where id = #{id} and logic_del = 1 for update")
    ReceivingEntity selectByIdForUpdate(@Param("id") Long id);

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
