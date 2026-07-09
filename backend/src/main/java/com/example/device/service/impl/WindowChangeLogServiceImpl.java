package com.example.device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
        
        baseMapper.insert(log);

        device.setWindowGroupId(newWindowGroupId);
        deviceMapper.updateById(device);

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
        
        wrapper.orderByDesc(WindowChangeLog::getCreatedAt);
        return list(wrapper);
    }
}