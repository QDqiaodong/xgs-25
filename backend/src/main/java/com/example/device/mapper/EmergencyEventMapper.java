package com.example.device.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.device.entity.EmergencyEvent;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface EmergencyEventMapper extends BaseMapper<EmergencyEvent> {

    /**
     * 行级锁定事件，保证同一事件的启用/回切/完成串行执行（重复点击、并发操作只有一个生效）。
     */
    @Select("SELECT * FROM t_emergency_event WHERE id = #{id} FOR UPDATE")
    EmergencyEvent selectForUpdate(@Param("id") Long id);
}
