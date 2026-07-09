package com.example.device.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.device.entity.Device;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface DeviceMapper extends BaseMapper<Device> {

    @Select("SELECT d.*, w.group_name as window_group_name " +
            "FROM t_device d LEFT JOIN t_window_group w ON d.window_group_id = w.id " +
            "WHERE 1=1 " +
            "AND (${condition}) " +
            "ORDER BY d.created_at DESC")
    List<Device> selectWithWindowGroup(@Param("condition") String condition);

    @Select("SELECT d.*, w.group_name as window_group_name " +
            "FROM t_device d LEFT JOIN t_window_group w ON d.window_group_id = w.id " +
            "WHERE d.id IN (SELECT dt.device_id FROM t_device_tag dt WHERE dt.tag_id = #{tagId}) " +
            "ORDER BY d.created_at DESC")
    List<Device> selectByTagId(@Param("tagId") Long tagId);
}