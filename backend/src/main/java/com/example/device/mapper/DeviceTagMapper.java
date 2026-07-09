package com.example.device.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.device.entity.DeviceTag;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

public interface DeviceTagMapper extends BaseMapper<DeviceTag> {

    @Delete("DELETE FROM t_device_tag WHERE device_id = #{deviceId}")
    void deleteByDeviceId(@Param("deviceId") Long deviceId);
}