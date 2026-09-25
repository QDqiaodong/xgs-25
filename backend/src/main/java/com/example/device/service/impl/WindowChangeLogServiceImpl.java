package com.example.device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.device.entity.Device;
import com.example.device.entity.WindowChangeLog;
import com.example.device.entity.WindowGroup;
import com.example.device.mapper.DeviceMapper;
import com.example.device.mapper.WindowChangeLogMapper;
import com.example.device.mapper.WindowGroupMapper;
import com.example.device.service.WindowChangeLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class WindowChangeLogServiceImpl extends ServiceImpl<WindowChangeLogMapper, WindowChangeLog> implements WindowChangeLogService {

    @Autowired
    private DeviceMapper deviceMapper;

    @Autowired
    private WindowGroupMapper windowGroupMapper;

    @Override
    @Transactional
    public boolean changeWindowGroup(Long deviceId, Long newWindowGroupId, String changeReason, String operator) {
        Device device = deviceMapper.selectById(deviceId);
        if (device == null) {
            return false;
        }

        Long oldWindowGroupId = device.getWindowGroupId();
        String oldWindowGroupName = null;
        String newWindowGroupName = null;

        if (oldWindowGroupId != null) {
            WindowGroup oldGroup = windowGroupMapper.selectById(oldWindowGroupId);
            if (oldGroup != null) {
                oldWindowGroupName = oldGroup.getGroupName();
            }
        }

        if (newWindowGroupId != null) {
            WindowGroup newGroup = windowGroupMapper.selectById(newWindowGroupId);
            if (newGroup != null) {
                newWindowGroupName = newGroup.getGroupName();
            }
        }

        WindowChangeLog log = new WindowChangeLog();
        log.setDeviceId(deviceId);
        log.setDeviceCode(device.getDeviceCode());
        log.setOldWindowGroupId(oldWindowGroupId);
        log.setOldWindowGroupName(oldWindowGroupName);
        log.setNewWindowGroupId(newWindowGroupId);
        log.setNewWindowGroupName(newWindowGroupName);
        log.setChangeReason(changeReason);
        log.setOperator(operator != null ? operator : "admin");
        // 普通单台变更一律标记为人工变更，不会覆盖应急事件快照
        log.setChangeType("MANUAL");

        baseMapper.insert(log);

        boolean groupChanged = !Objects.equals(oldWindowGroupId, newWindowGroupId);
        UpdateWrapper<Device> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("id", deviceId)
                .set("window_group_id", newWindowGroupId);
        if (groupChanged) {
            // 人工调整脱离应急事件控制，回切时该设备会进入冲突保留清单
            updateWrapper.set("active_emergency_event_id", null);
        }
        deviceMapper.update(null, updateWrapper);

        return true;
    }

    @Override
    public List<WindowChangeLog> getLogsByDeviceId(Long deviceId) {
        LambdaQueryWrapper<WindowChangeLog> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WindowChangeLog::getDeviceId, deviceId);
        wrapper.orderByDesc(WindowChangeLog::getCreatedAt);
        return list(wrapper);
    }

    @Override
    public List<WindowChangeLog> getLogs(Map<String, Object> params) {
        LambdaQueryWrapper<WindowChangeLog> wrapper = new LambdaQueryWrapper<>();

        if (params.containsKey("deviceId")) {
            wrapper.eq(WindowChangeLog::getDeviceId, params.get("deviceId"));
        }
        if (params.containsKey("deviceCode")) {
            wrapper.like(WindowChangeLog::getDeviceCode, params.get("deviceCode"));
        }
        if (params.containsKey("operator")) {
            wrapper.eq(WindowChangeLog::getOperator, params.get("operator"));
        }
        if (params.containsKey("changeType")) {
            Object changeType = params.get("changeType");
            if (changeType != null && !"".equals(changeType.toString())) {
                wrapper.eq(WindowChangeLog::getChangeType, changeType);
            }
        }
        if (params.containsKey("emergencyEventId")) {
            Object eventId = params.get("emergencyEventId");
            if (eventId != null && !"".equals(eventId.toString())) {
                wrapper.eq(WindowChangeLog::getEmergencyEventId, eventId);
            }
        }

        wrapper.orderByDesc(WindowChangeLog::getCreatedAt);
        return list(wrapper);
    }
}
