package com.example.device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.device.common.BusinessException;
import com.example.device.common.EmergencyConstants;
import com.example.device.dto.DeviceEmergencyInfo;
import com.example.device.dto.EmergencyEventCreateRequest;
import com.example.device.dto.EmergencyPreviewVO;
import com.example.device.entity.Device;
import com.example.device.entity.EmergencyDevice;
import com.example.device.entity.EmergencyEvent;
import com.example.device.entity.WindowChangeLog;
import com.example.device.entity.WindowGroup;
import com.example.device.mapper.DeviceMapper;
import com.example.device.mapper.EmergencyDeviceMapper;
import com.example.device.mapper.EmergencyEventMapper;
import com.example.device.mapper.WindowChangeLogMapper;
import com.example.device.mapper.WindowGroupMapper;
import com.example.device.service.EmergencyEventService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class EmergencyEventServiceImpl extends ServiceImpl<EmergencyEventMapper, EmergencyEvent>
        implements EmergencyEventService {

    private static final DateTimeFormatter EVENT_NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Autowired
    private DeviceMapper deviceMapper;

    @Autowired
    private WindowGroupMapper windowGroupMapper;

    @Autowired
    private EmergencyDeviceMapper emergencyDeviceMapper;

    @Autowired
    private WindowChangeLogMapper windowChangeLogMapper;

    // ============================== 查询 ==============================

    @Override
    public EmergencyPreviewVO preview(Long stopWindowGroupId) {
        if (stopWindowGroupId == null) {
            throw new BusinessException("请选择停办分组");
        }
        WindowGroup stopGroup = windowGroupMapper.selectById(stopWindowGroupId);
        if (stopGroup == null) {
            throw new BusinessException("停办分组不存在");
        }
        EmergencyPreviewVO vo = new EmergencyPreviewVO();
        vo.setStopWindowGroupId(stopGroup.getId());
        vo.setStopWindowGroupName(stopGroup.getGroupName());
        vo.setOnlineCount(deviceMapper.selectOnlineByGroup(stopWindowGroupId).size());
        vo.setOfflineCount(deviceMapper.selectOfflineByGroup(stopWindowGroupId).size());
        return vo;
    }

    @Override
    public List<EmergencyEvent> listEvents(Map<String, Object> params) {
        LambdaQueryWrapper<EmergencyEvent> wrapper = new LambdaQueryWrapper<>();
        if (params != null) {
            if (params.get("status") != null && !"".equals(params.get("status"))) {
                wrapper.eq(EmergencyEvent::getStatus, params.get("status"));
            }
            if (params.get("eventNo") != null && !"".equals(params.get("eventNo"))) {
                wrapper.like(EmergencyEvent::getEventNo, params.get("eventNo"));
            }
            if (params.get("stopWindowGroupId") != null && !"".equals(params.get("stopWindowGroupId"))) {
                wrapper.eq(EmergencyEvent::getStopWindowGroupId, params.get("stopWindowGroupId"));
            }
        }
        wrapper.orderByDesc(EmergencyEvent::getCreatedAt);
        return list(wrapper);
    }

    @Override
    public EmergencyEvent getDetail(Long eventId) {
        EmergencyEvent event = getById(eventId);
        if (event == null) {
            throw new BusinessException("应急事件不存在");
        }
        return event;
    }

    @Override
    public List<EmergencyDevice> getEventDevices(Long eventId) {
        EmergencyEvent event = getById(eventId);
        if (event == null) {
            throw new BusinessException("应急事件不存在");
        }
        LambdaQueryWrapper<EmergencyDevice> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EmergencyDevice::getEmergencyEventId, eventId);
        wrapper.orderByAsc(EmergencyDevice::getId);
        List<EmergencyDevice> devices = emergencyDeviceMapper.selectList(wrapper);

        // 补充设备当前在线状态与当前所在分组名称（快照之外的实时信息；
        // origin/backup 分组名称仍以快照为准，不随后续改名反推）
        List<Long> deviceIds = devices.stream()
                .map(EmergencyDevice::getDeviceId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        Map<Long, Device> deviceMap = new HashMap<>();
        if (!deviceIds.isEmpty()) {
            deviceMapper.selectBatchIds(deviceIds)
                    .forEach(d -> deviceMap.put(d.getId(), d));
        }
        devices.forEach(ed -> {
            Device current = deviceMap.get(ed.getDeviceId());
            if (current != null) {
                ed.setDeviceStatus(current.getStatus());
                ed.setCurrentGroupId(current.getWindowGroupId());
                // 已回切/冲突确认的设备保留结果确认时的名称记录；仍在进行中的设备展示实时名称
                if (EmergencyConstants.RESULT_TAKEOVER.equals(ed.getResult())
                        || EmergencyConstants.RESULT_NOT_TAKEOVER.equals(ed.getResult())) {
                    ed.setCurrentGroupName(resolveGroupName(current.getWindowGroupId(), null));
                }
            }
        });
        return devices;
    }

    // ============================== 创建 ==============================

    @Override
    @Transactional
    public EmergencyEvent createEvent(EmergencyEventCreateRequest request) {
        if (request.getStopWindowGroupId() == null || request.getBackupWindowGroupId() == null) {
            throw new BusinessException("停办分组和备用分组均不能为空");
        }
        if (request.getStopWindowGroupId().equals(request.getBackupWindowGroupId())) {
            throw new BusinessException("备用分组不能与停办分组相同");
        }
        WindowGroup stopGroup = windowGroupMapper.selectById(request.getStopWindowGroupId());
        if (stopGroup == null) {
            throw new BusinessException("停办分组不存在");
        }
        WindowGroup backupGroup = windowGroupMapper.selectById(request.getBackupWindowGroupId());
        if (backupGroup == null) {
            throw new BusinessException("备用分组不存在");
        }
        if (backupGroup.getStatus() == null || backupGroup.getStatus() != 1) {
            throw new BusinessException("备用分组已停用，无法创建应急事件");
        }

        EmergencyEvent event = new EmergencyEvent();
        event.setEventNo(generateEventNo());
        event.setStopWindowGroupId(stopGroup.getId());
        event.setStopWindowGroupName(stopGroup.getGroupName());
        event.setBackupWindowGroupId(backupGroup.getId());
        event.setBackupWindowGroupName(backupGroup.getGroupName());
        event.setStartReason(request.getStartReason());
        event.setOperator(request.getOperator() != null ? request.getOperator() : "admin");
        event.setStatus(EmergencyConstants.STATUS_PENDING);
        event.setTakeoverCount(0);
        event.setNotTakeoverCount(0);
        event.setRestoredCount(0);
        event.setConflictCount(0);
        event.setRetainManualConfirmed(0);
        save(event);
        return event;
    }

    private String generateEventNo() {
        return "EMG-" + LocalDateTime.now().format(EVENT_NO_FORMAT)
                + "-" + ThreadLocalRandom.current().nextInt(100, 999);
    }

    // ============================== 启用 ==============================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EmergencyEvent activate(Long eventId, String operator) {
        // 1. 锁定事件行：并发/重复点击只有一个线程能进入状态迁移
        EmergencyEvent event = baseMapper.selectByIdForUpdate(eventId);
        if (event == null) {
            throw new BusinessException("应急事件不存在");
        }
        if (!EmergencyConstants.STATUS_PENDING.equals(event.getStatus())) {
            throw new BusinessException("当前事件状态为「" + statusText(event.getStatus())
                    + "」，仅待启用事件可以启用，重复启用不会生效");
        }

        // 2. 前置校验（事件行锁内），失败则整体回滚，绝不产生部分迁移
        WindowGroup stopGroup = windowGroupMapper.selectById(event.getStopWindowGroupId());
        if (stopGroup == null) {
            throw new BusinessException("停办分组已不存在，启用被拒绝");
        }
        WindowGroup backupGroup = windowGroupMapper.selectById(event.getBackupWindowGroupId());
        if (backupGroup == null) {
            throw new BusinessException("备用分组已不存在，启用被拒绝");
        }
        if (backupGroup.getStatus() == null || backupGroup.getStatus() != 1) {
            throw new BusinessException("备用分组已停用，启用被拒绝");
        }
        if (Objects.equals(event.getStopWindowGroupId(), event.getBackupWindowGroupId())) {
            throw new BusinessException("备用分组与停办分组相同，启用被拒绝");
        }

        // 3. 锁定停办分组内在线设备（按ID升序，避免并发死锁）
        List<Device> onlineDevices = deviceMapper.selectOnlineByGroupForUpdate(event.getStopWindowGroupId());
        if (onlineDevices.isEmpty()) {
            throw new BusinessException("事件范围内没有可接管的在线设备，启用被拒绝");
        }
        List<Long> onlineIds = onlineDevices.stream().map(Device::getId).collect(Collectors.toList());

        // 4. 当前读校验：这些设备不能正处于其它进行中的事件（同一设备多条快照时按设备去重）
        List<DeviceEmergencyInfo> blocking = emergencyDeviceMapper.selectBlockingDevices(onlineIds).stream()
                .collect(Collectors.toMap(DeviceEmergencyInfo::getDeviceId, info -> info, (a, b) -> a))
                .values().stream().findAny().map(List::of).orElse(Collections.emptyList());
        if (!blocking.isEmpty()) {
            DeviceEmergencyInfo first = blocking.get(0);
            throw new BusinessException("设备已被进行中的应急事件 " + first.getEmergencyEventNo()
                    + " 接管，本次启用被拒绝");
        }

        // 5. 逐台快照 + 迁移 + 台账，全部在同一事务内
        LocalDateTime now = LocalDateTime.now();
        String reason = emergencyTakeoverReason(event);
        for (Device device : onlineDevices) {
            insertSnapshot(event, device, EmergencyConstants.RESULT_TAKEOVER,
                    device.getWindowGroupId(), stopGroup.getGroupName(),
                    backupGroup.getId(), backupGroup.getGroupName(), "启用时在线，已接管至备用分组");

            WindowChangeLog log = buildLog(device, device.getWindowGroupId(),
                    resolveGroupName(device.getWindowGroupId(), stopGroup.getGroupName()),
                    backupGroup.getId(), backupGroup.getGroupName(),
                    reason, event.getOperator(), EmergencyConstants.TYPE_EMERGENCY_TAKEOVER, event);
            windowChangeLogMapper.insert(log);

            device.setWindowGroupId(backupGroup.getId());
            deviceMapper.updateById(device);
        }

        // 6. 离线设备不迁移，但写入未接管清单
        List<Device> offlineDevices = deviceMapper.selectOfflineByGroup(event.getStopWindowGroupId());
        for (Device device : offlineDevices) {
            insertSnapshot(event, device, EmergencyConstants.RESULT_NOT_TAKEOVER,
                    device.getWindowGroupId(), stopGroup.getGroupName(),
                    backupGroup.getId(), backupGroup.getGroupName(), "启用时设备离线，未接管，待后续处置");
        }

        // 7. 固化快照名称并迁移事件状态
        event.setStopWindowGroupName(stopGroup.getGroupName());
        event.setBackupWindowGroupName(backupGroup.getGroupName());
        event.setStatus(EmergencyConstants.STATUS_ACTIVE);
        event.setTakeoverCount(onlineDevices.size());
        event.setNotTakeoverCount(offlineDevices.size());
        event.setActivatedAt(now);
        if (operator != null) {
            event.setOperator(operator);
        }
        updateById(event);

        return event;
    }

    private void insertSnapshot(EmergencyEvent event, Device device, String result,
                                Long originGroupId, String originGroupName,
                                Long backupGroupId, String backupGroupName, String remark) {
        EmergencyDevice snapshot = new EmergencyDevice();
        snapshot.setEmergencyEventId(event.getId());
        snapshot.setDeviceId(device.getId());
        snapshot.setDeviceCode(device.getDeviceCode());
        snapshot.setDeviceName(device.getDeviceName());
        snapshot.setOriginGroupId(originGroupId);
        snapshot.setOriginGroupName(originGroupName);
        snapshot.setBackupGroupId(backupGroupId);
        snapshot.setBackupGroupName(backupGroupName);
        snapshot.setCurrentGroupId(device.getWindowGroupId());
        snapshot.setCurrentGroupName(originGroupName);
        snapshot.setResult(result);
        snapshot.setRemark(remark);
        emergencyDeviceMapper.insert(snapshot);
    }

    // ============================== 回切 ==============================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EmergencyEvent rollback(Long eventId, String operator) {
        EmergencyEvent event = baseMapper.selectByIdForUpdate(eventId);
        if (event == null) {
            throw new BusinessException("应急事件不存在");
        }
        if (EmergencyConstants.STATUS_PENDING.equals(event.getStatus())) {
            throw new BusinessException("事件尚未启用，无法回切");
        }
        if (EmergencyConstants.STATUS_COMPLETED.equals(event.getStatus())) {
            throw new BusinessException("事件已完成，不能再次回切");
        }
        // CONFIRMING 状态重复点击回切：幂等返回当前事件，不重复恢复
        if (EmergencyConstants.STATUS_CONFIRMING.equals(event.getStatus())) {
            return event;
        }

        // 锁定接管成功的逐台快照
        List<EmergencyDevice> takeoverSnapshots =
                emergencyDeviceMapper.selectByEventAndResultForUpdate(eventId, EmergencyConstants.RESULT_TAKEOVER);
        List<Long> deviceIds = takeoverSnapshots.stream()
                .map(EmergencyDevice::getDeviceId)
                .collect(Collectors.toList());
        // 按ID升序锁定设备行，避免与人工单台变更并发交错及死锁
        Map<Long, Device> lockedDevices = new HashMap<>();
        if (!deviceIds.isEmpty()) {
            emergencyDeviceMapper.selectDevicesByIdsForUpdate(deviceIds)
                    .forEach(d -> lockedDevices.put(d.getId(), d));
        }

        String reason = emergencyRollbackReason(event);
        int restoredCount = 0;
        int conflictCount = 0;

        for (EmergencyDevice snapshot : takeoverSnapshots) {
            Device device = lockedDevices.get(snapshot.getDeviceId());
            if (device == null) {
                // 设备已被删除，无法恢复，按冲突保留处理
                conflictCount++;
                snapshot.setResult(EmergencyConstants.RESULT_CONFLICT);
                snapshot.setRemark("设备已被删除，无法恢复，保留快照记录");
                emergencyDeviceMapper.updateById(snapshot);
                continue;
            }
            Long currentGroupId = device.getWindowGroupId();
            String currentGroupName = resolveGroupName(currentGroupId, null);
            snapshot.setCurrentGroupId(currentGroupId);
            snapshot.setCurrentGroupName(currentGroupName);

            // 仅恢复仍在本事件备用分组的设备；被人工调到其他分组的保留现状并记冲突
            if (Objects.equals(currentGroupId, event.getBackupWindowGroupId())) {
                WindowChangeLog log = buildLog(device, currentGroupId, event.getBackupWindowGroupName(),
                        snapshot.getOriginGroupId(), snapshot.getOriginGroupName(),
                        reason, operator != null ? operator : event.getOperator(),
                        EmergencyConstants.TYPE_EMERGENCY_ROLLBACK, event);
                windowChangeLogMapper.insert(log);

                device.setWindowGroupId(snapshot.getOriginGroupId());
                deviceMapper.updateById(device);

                snapshot.setResult(EmergencyConstants.RESULT_RESTORED);
                snapshot.setCurrentGroupId(snapshot.getOriginGroupId());
                snapshot.setCurrentGroupName(snapshot.getOriginGroupName());
                snapshot.setRemark("停办结束回切，已恢复至接管前分组");
                restoredCount++;
            } else {
                snapshot.setResult(EmergencyConstants.RESULT_CONFLICT);
                String groupText = currentGroupName != null ? currentGroupName
                        : (currentGroupId == null ? "未分配" : "分组ID:" + currentGroupId);
                snapshot.setRemark("事件期间被人工调整至「" + groupText + "」，按规则保留现状，不自动回切");
                conflictCount++;
            }
            emergencyDeviceMapper.updateById(snapshot);
        }

        // 未接管（离线）设备保持 NOT_TAKEOVER，计入未接管清单，不影响冲突判定
        int notTakeoverCount = countByResult(eventId, EmergencyConstants.RESULT_NOT_TAKEOVER);

        event.setRestoredCount(restoredCount);
        event.setConflictCount(conflictCount);
        event.setNotTakeoverCount(notTakeoverCount);
        event.setRolledBackAt(LocalDateTime.now());
        if (operator != null) {
            event.setOperator(operator);
        }
        if (conflictCount > 0) {
            // 存在冲突：已恢复设备正常提交；事件进入待确认，必须人工确认“保留人工调整”才能完成。
            // 注意不能回滚事务，否则已恢复的设备会与事件状态不一致。
            event.setStatus(EmergencyConstants.STATUS_CONFIRMING);
            event.setRetainManualConfirmed(0);
            updateById(event);
            return event;
        }

        // 无冲突：直接完成
        event.setStatus(EmergencyConstants.STATUS_COMPLETED);
        event.setRetainManualConfirmed(0);
        event.setCompletedAt(LocalDateTime.now());
        updateById(event);
        return event;
    }

    // ============================== 冲突确认完成 ==============================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EmergencyEvent confirmRetain(Long eventId, String operator) {
        EmergencyEvent event = baseMapper.selectByIdForUpdate(eventId);
        if (event == null) {
            throw new BusinessException("应急事件不存在");
        }
        if (EmergencyConstants.STATUS_COMPLETED.equals(event.getStatus())) {
            throw new BusinessException("事件已完成，无需重复确认");
        }
        if (!EmergencyConstants.STATUS_CONFIRMING.equals(event.getStatus())) {
            throw new BusinessException("仅处于「待确认冲突」状态的事件可以确认保留人工调整");
        }
        int conflicts = countByResult(eventId, EmergencyConstants.RESULT_CONFLICT);
        if (conflicts <= 0) {
            // 理论不会发生，防御性处理
            throw new BusinessException("当前事件不存在冲突设备，无需确认");
        }
        event.setRetainManualConfirmed(1);
        event.setStatus(EmergencyConstants.STATUS_COMPLETED);
        event.setCompletedAt(LocalDateTime.now());
        if (operator != null) {
            event.setOperator(operator);
        }
        updateById(event);
        return event;
    }

    // ============================== 删除 ==============================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deletePendingEvent(Long eventId) {
        EmergencyEvent event = getById(eventId);
        if (event == null) {
            throw new BusinessException("应急事件不存在");
        }
        if (!EmergencyConstants.STATUS_PENDING.equals(event.getStatus())) {
            throw new BusinessException("仅待启用事件可以删除，已启用事件保留完整历史");
        }
        LambdaQueryWrapper<EmergencyDevice> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EmergencyDevice::getEmergencyEventId, eventId);
        emergencyDeviceMapper.delete(wrapper);
        return removeById(eventId);
    }

    // ============================== 工具方法 ==============================

    private int countByResult(Long eventId, String result) {
        LambdaQueryWrapper<EmergencyDevice> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(EmergencyDevice::getEmergencyEventId, eventId);
        wrapper.eq(EmergencyDevice::getResult, result);
        return Math.toIntExact(emergencyDeviceMapper.selectCount(wrapper));
    }

    private String resolveGroupName(Long groupId, String fallback) {
        if (groupId == null) {
            return fallback;
        }
        WindowGroup group = windowGroupMapper.selectById(groupId);
        return group != null ? group.getGroupName() : fallback;
    }

    private WindowChangeLog buildLog(Device device, Long oldGroupId, String oldGroupName,
                                     Long newGroupId, String newGroupName,
                                     String reason, String operator, String changeType,
                                     EmergencyEvent event) {
        WindowChangeLog log = new WindowChangeLog();
        log.setDeviceId(device.getId());
        log.setDeviceCode(device.getDeviceCode());
        log.setOldWindowGroupId(oldGroupId);
        log.setOldWindowGroupName(oldGroupName);
        log.setNewWindowGroupId(newGroupId);
        log.setNewWindowGroupName(newGroupName);
        log.setChangeReason(reason);
        log.setOperator(operator != null ? operator : "admin");
        log.setChangeType(changeType);
        log.setEmergencyEventId(event.getId());
        log.setEmergencyEventNo(event.getEventNo());
        return log;
    }

    private String emergencyTakeoverReason(EmergencyEvent event) {
        return "【应急接管】事件" + event.getEventNo() + "，停办分组「"
                + event.getStopWindowGroupName() + "」因「"
                + (event.getStartReason() != null ? event.getStartReason() : "停办")
                + "」整组停办，接管至备用分组「" + event.getBackupWindowGroupName() + "」";
    }

    private String emergencyRollbackReason(EmergencyEvent event) {
        return "【应急回切】事件" + event.getEventNo() + "，停办结束，由备用分组「"
                + event.getBackupWindowGroupName() + "」回切至接管前分组「"
                + event.getStopWindowGroupName() + "」";
    }

    private String statusText(String status) {
        if (status == null) {
            return "未知";
        }
        switch (status) {
            case EmergencyConstants.STATUS_PENDING: return "待启用";
            case EmergencyConstants.STATUS_ACTIVE: return "进行中";
            case EmergencyConstants.STATUS_CONFIRMING: return "待确认冲突";
            case EmergencyConstants.STATUS_COMPLETED: return "已完成";
            default: return status;
        }
    }
}
