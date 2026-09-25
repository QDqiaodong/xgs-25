package com.example.device.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.device.entity.Device;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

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
     * 应急接管的原子迁移：只有设备仍停留在停办分组、且未被其他事件接管时才更新。
     * 并发下更新行数为0即说明状态已被改动，调用方必须整体回滚事务，禁止部分迁移。
     */
    @Update("UPDATE t_device SET window_group_id = #{backupGroupId}, active_emergency_event_id = #{eventId} " +
            "WHERE id = #{deviceId} AND window_group_id = #{suspendedGroupId} " +
            "AND active_emergency_event_id IS NULL")
    int takeoverDevice(@Param("deviceId") Long deviceId,
                       @Param("suspendedGroupId") Long suspendedGroupId,
                       @Param("backupGroupId") Long backupGroupId,
                       @Param("eventId") Long eventId);

    /**
     * 应急回切的原子恢复：只有设备仍处于本事件备用分组、占用仍属于本事件时才迁回。
     * 返回0说明设备已被人工调整或事件归属变化，调用方按冲突保留处理。
     */
    @Update("UPDATE t_device SET window_group_id = #{originalGroupId}, active_emergency_event_id = NULL " +
            "WHERE id = #{deviceId} AND window_group_id = #{backupGroupId} " +
            "AND active_emergency_event_id = #{eventId}")
    int restoreDevice(@Param("deviceId") Long deviceId,
                      @Param("backupGroupId") Long backupGroupId,
                      @Param("originalGroupId") Long originalGroupId,
                      @Param("eventId") Long eventId);

    /**
     * 人工窗口变更后解除事件占用（MyBatis-Plus的updateById默认忽略null字段，需要显式置空）。
     */
    @Update("UPDATE t_device SET active_emergency_event_id = NULL WHERE id = #{deviceId}")
    void clearEmergencyHold(@Param("deviceId") Long deviceId);
}
