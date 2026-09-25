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

    /**
     * 行锁查询单台设备，用于人工变更窗口时与应急启用/回切串行化。
     */
    @Select("SELECT * FROM t_device WHERE id = #{id} FOR UPDATE")
    Device selectByIdForUpdate(@Param("id") Long id);

    /**
     * 锁定停办分组内的在线设备（回切/接管前持有设备行锁）。
     */
    @Select("SELECT * FROM t_device WHERE window_group_id = #{groupId} AND status = 1 " +
            "ORDER BY id ASC FOR UPDATE")
    List<Device> selectOnlineByGroupForUpdate(@Param("groupId") Long groupId);

    /**
     * 停办分组内在线设备（普通读，预检用）。
     */
    @Select("SELECT * FROM t_device WHERE window_group_id = #{groupId} AND status = 1 ORDER BY id ASC")
    List<Device> selectOnlineByGroup(@Param("groupId") Long groupId);

    /**
     * 停办分组内离线设备（离线设备不会被迁移，但要写入未接管清单）。
     */
    @Select("SELECT * FROM t_device WHERE window_group_id = #{groupId} AND status = 0 ORDER BY id ASC")
    List<Device> selectOfflineByGroup(@Param("groupId") Long groupId);
}
