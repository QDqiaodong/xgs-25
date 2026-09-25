package com.example.device.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.device.dto.DeviceEmergencyInfo;
import com.example.device.entity.Device;
import com.example.device.entity.EmergencyDevice;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface EmergencyDeviceMapper extends BaseMapper<EmergencyDevice> {

    /**
     * 锁定一批设备（按ID升序），用于启用/回切时避免并发迁移与死锁。
     */
    @Select("<script>"
            + "SELECT * FROM t_device WHERE id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "ORDER BY id ASC FOR UPDATE"
            + "</script>")
    List<Device> selectDevicesByIdsForUpdate(@Param("ids") List<Long> ids);

    /**
     * 针对候选设备，检查是否已被其它进行中事件（ACTIVE/CONFIRMING）逐台接管。
     * 采用当前读锁定，防止两个事件并发启用时漏判。
     */
    @Select("<script>"
            + "SELECT d.id AS deviceId, ed.emergency_event_id AS emergencyEventId, e.event_no AS emergencyEventNo, "
            + "e.stop_window_group_name AS emergencyStopGroupName "
            + "FROM t_device d "
            + "JOIN t_emergency_device ed ON ed.device_id = d.id "
            + "JOIN t_emergency_event e ON e.id = ed.emergency_event_id "
            + "WHERE d.id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "AND e.status IN ('ACTIVE', 'CONFIRMING') "
            + "AND ed.result IN ('TAKEOVER', 'CONFLICT') "
            + "ORDER BY d.id ASC FOR UPDATE"
            + "</script>")
    List<DeviceEmergencyInfo> selectBlockingDevices(@Param("ids") List<Long> ids);

    /**
     * 批量补充设备列表的应急接管归属（普通读，列表展示用）。
     * emergencyStatus：
     *   TAKEN_OVER        接管中（仍在事件内的接管设备）
     *   CONFLICT_PENDING  事件回切后待确认冲突
     *   NOT_TAKEN_OVER    事件范围内但启用时离线、未接管
     */
    @Select("<script>"
            + "SELECT d.id AS deviceId, ed.emergency_event_id AS emergencyEventId, e.event_no AS emergencyEventNo, "
            + "CASE "
            + "WHEN ed.result = 'NOT_TAKEOVER' THEN 'NOT_TAKEN_OVER' "
            + "WHEN e.status = 'CONFIRMING' THEN 'CONFLICT_PENDING' "
            + "ELSE 'TAKEN_OVER' END AS emergencyStatus, "
            + "e.stop_window_group_name AS emergencyStopGroupName "
            + "FROM t_device d "
            + "JOIN t_emergency_device ed ON ed.device_id = d.id "
            + "JOIN t_emergency_event e ON e.id = ed.emergency_event_id "
            + "WHERE d.id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> "
            + "AND e.status IN ('ACTIVE', 'CONFIRMING') "
            + "AND ed.result IN ('TAKEOVER', 'CONFLICT', 'NOT_TAKEOVER')"
            + "</script>")
    List<DeviceEmergencyInfo> selectEmergencyInfoByDeviceIds(@Param("ids") List<Long> ids);

    /**
     * 查询单台设备当前进行中的接管事件归属（普通读，人工调整前校验用）。
     */
    @Select("SELECT d.id AS deviceId, ed.emergency_event_id AS emergencyEventId, e.event_no AS emergencyEventNo, "
            + "'TAKEN_OVER' AS emergencyStatus, e.stop_window_group_name AS emergencyStopGroupName "
            + "FROM t_device d "
            + "JOIN t_emergency_device ed ON ed.device_id = d.id "
            + "JOIN t_emergency_event e ON e.id = ed.emergency_event_id "
            + "WHERE d.id = #{deviceId} AND e.status = 'ACTIVE' "
            + "AND ed.result = 'TAKEOVER' LIMIT 1")
    DeviceEmergencyInfo selectActiveInfoByDeviceId(@Param("deviceId") Long deviceId);

    /**
     * 锁定某事件下指定结果的逐台快照，用于回切。
     */
    @Select("SELECT * FROM t_emergency_device WHERE emergency_event_id = #{eventId} AND result = #{result} FOR UPDATE")
    List<EmergencyDevice> selectByEventAndResultForUpdate(@Param("eventId") Long eventId,
                                                          @Param("result") String result);
}
