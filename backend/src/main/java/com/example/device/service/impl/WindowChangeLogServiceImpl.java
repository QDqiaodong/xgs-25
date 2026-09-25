package com.example.device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.device.common.BusinessException;
import com.example.device.common.EmergencyConstants;
import com.example.device.dto.DeviceEmergencyInfo;
import com.example.device.dto.ManualChangeResult;
import com.example.device.entity.Device;
import com.example.device.entity.WindowChangeLog;
import com.example.device.entity.WindowGroup;
import com.example.device.mapper.DeviceMapper;
import com.example.device.mapper.EmergencyDeviceMapper;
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

    @Autowired
    private EmergencyDeviceMapper emergencyDeviceMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ManualChangeResult changeWindowGroup(Long deviceId, Long newWindowGroupId, String changeReason,
                                                String operator, boolean force) {
        // 锁定设备行：与应急启用/回切的设备锁串行，避免与批量接管交错
        Device device = deviceMapper.selectByIdForUpdate(deviceId);
        if (device == null) {
            throw new BusinessException("设备不存在");
        }

        ManualChangeResult result = new ManualChangeResult();

        // 该设备是否正处于进行中的应急接管（仍在事件内）
        DeviceEmergencyInfo active = emergencyDeviceMapper.selectActiveInfoByDeviceId(deviceId);
        boolean sameGroup = Objects.equals(device.getWindowGroupId(), newWindowGroupId);
        if (active != null && !force && !sameGroup) {
            // 不静默覆盖：要求工作人员显式确认，该调整将在回切时作为冲突保留
            result.setSuccess(false);
            result.setNeedConfirm(true);
            result.setEmergencyEventId(active.getEmergencyEventId());
            result.setEmergencyEventNo(active.getEmergencyEventNo());
            result.setWarning("设备正处于应急事件 " + active.getEmergencyEventNo()
                    + " 接管中（停办分组：" + active.getEmergencyStopGroupName()
                    + "）。继续人工调整不会修改接管快照，但停办结束回切时该设备将列为冲突项并保留现状，是否继续？");
            return result;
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

        if (active != null && !sameGroup) {
            // 显式确认后的人工调整：在台账中明确标识，不触碰应急逐台快照
            log.setChangeType(EmergencyConstants.TYPE_MANUAL_EVENT);
            log.setEmergencyEventId(active.getEmergencyEventId());
            log.setEmergencyEventNo(active.getEmergencyEventNo());
            if (changeReason == null || changeReason.isBlank()) {
                log.setChangeReason("应急事件 " + active.getEmergencyEventNo() + " 期间人工调整");
            }
        } else {
            log.setChangeType(EmergencyConstants.TYPE_NORMAL);
        }

        baseMapper.insert(log);

        device.setWindowGroupId(newWindowGroupId);
        deviceMapper.updateById(device);

        result.setSuccess(true);
        result.setNeedConfirm(false);
        return result;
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

        if (params.containsKey("deviceId") && params.get("deviceId") != null
                && !"".equals(params.get("deviceId"))) {
            wrapper.eq(WindowChangeLog::getDeviceId, params.get("deviceId"));
        }
        if (params.containsKey("deviceCode") && params.get("deviceCode") != null
                && !"".equals(params.get("deviceCode"))) {
            wrapper.like(WindowChangeLog::getDeviceCode, params.get("deviceCode"));
        }
        if (params.containsKey("operator") && params.get("operator") != null
                && !"".equals(params.get("operator"))) {
            wrapper.eq(WindowChangeLog::getOperator, params.get("operator"));
        }
        if (params.containsKey("changeType") && params.get("changeType") != null
                && !"".equals(params.get("changeType"))) {
            wrapper.eq(WindowChangeLog::getChangeType, params.get("changeType"));
        }
        if (params.containsKey("emergencyEventId") && params.get("emergencyEventId") != null
                && !"".equals(params.get("emergencyEventId"))) {
            wrapper.eq(WindowChangeLog::getEmergencyEventId, params.get("emergencyEventId"));
        }

        wrapper.orderByDesc(WindowChangeLog::getCreatedAt);
        return list(wrapper);
    }
}
