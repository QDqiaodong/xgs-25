package com.example.device.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.device.entity.EmergencyEvent;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface EmergencyEventMapper extends BaseMapper<EmergencyEvent> {

    /**
     * 行锁查询事件。启用/回切/确认必须先持锁，保证同一事件并发操作只生效一次。
     */
    @Select("SELECT * FROM t_emergency_event WHERE id = #{id} FOR UPDATE")
    EmergencyEvent selectByIdForUpdate(@Param("id") Long id);
}
