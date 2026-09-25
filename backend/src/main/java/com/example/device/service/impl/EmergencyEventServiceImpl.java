package com.example.device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.device.common.BizException;
import com.example.device.entity.Device;
import com.example.device.entity.EmergencyEvent;
import com.example.device.entity.EmergencyEventDevice;
import com.example.device.entity.WindowChangeLog;
import com.example.device.entity.WindowGroup;
import com.example.device.mapper.DeviceMapper;
import com.example.device.mapper.EmergencyEventDeviceMapper;
import com.example.device.mapper.EmergencyEventMapper;
import com.example.device.mapper.WindowChangeLogMapper;
import com.example.device.mapper.WindowGroupMapper;
import com.example.device.service.EmergencyEventService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class EmergencyEventServiceImpl extends ServiceImpl<EmergencyEventMapper, EmergencyEvent> implements EmergencyEventService {

    @Autowired
    private EmergencyEventDeviceMapper eventDeviceMapper;

    @Autowired
    private DeviceMapper deviceMapper;

    @Autowired
    private WindowGroupMapper windowGroupMapper;

    @Autowired
    private WindowChangeLogMapper windowChangeLogMapper;

    @Override
    public List<EmergencyEvent> listEvents(Map<String, Object> params) {
        LambdaQueryWrapper<EmergencyEvent> wrapper = new LambdaQueryWrapper<>();
        Object status = params.get("status");
        if (status != null && !"".equals(status.toString())) {
            wrapper.eq(EmergencyEvent::getStatus, status);
        }
        Object eventName = params.get("eventName");
        if (eventName != null && !"".equals(eventName.toString())) {
            wrapper.like(EmergencyEvent::getEventName, eventName);
        }
        wrapper.orderByDesc(EmergencyEvent::getCreatedAt);
        return list(wrapper);
    }

    @Override
    @Transactional
    public EmergencyEvent createEvent(EmergencyEvent event) {
        if (event.getSuspendedGroupId() == null) {
            throw new BizException("请选择停办分组");
        }
        if (event.getBackupGroupId() == null) {
            throw new BizException("请选择备用分组");
        }
        if (event.getSuspendedGroupId().equals(event.getBackupGroupId())) {
            throw new BizException("备用分组不能与停办分组相同");
        }
        if (!StringUtils.hasText(event.getReason())) {
            throw new BizException("请填写停办原因");
        }
        if (!StringUtils.hasText(event.getOperator())) {
            throw new BizException("请填写操作人");
        }

        WindowGroup suspended = windowGroupMapper.selectById(event.getSuspendedGroupId());
        if (suspended == null) {
            throw new BizException("停办分组不存在");
        }
        WindowGroup backup = windowGroupMapper.selectById(event.getBackupGroupId());
        if (backup == null) {
            throw new BizException("备用分组不存在");
        }
        if (backup.getStatus() == null || backup.getStatus() != 1) {
            throw new BizException("备用分组已停用，不能作为接管目标");
        }

        // 冻结分组名称快照，历史详情不依赖后来变化的分组名称反推
        event.setSuspendedGroupName(suspended.getGroupName());
        event.setBackupGroupName(backup.getGroupName());
        if (!StringUtils.hasText(event.getEventName())) {
            event.setEventName(suspended.getGroupName() + "停办应急-"
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")));
        }
        event.setStatus(EmergencyEvent.STATUS_DRAFT);
        event.setConflictConfirmed(0);
        event.setTakenCount(0);
        event.setNotTakenCount(0);
        event.setRestoredCount(0);
        event.setConflictCount(0);
        save(event);
        return event;
    }

    @Override
    public EmergencyEvent getEventDetail(Long id) {
        EmergencyEvent event = getById(id);
        if (event == null) {
            throw new BizException("应急事件不存在");
        }
        event.setDevices(loadSnapshots(id));
        return event;
    }

    @Override
    @Transactional
    public EmergencyEvent activateEvent(Long id, String operator) {
        // SELECT ... FOR UPDATE 锁定事件行：重复点击/两名工作人员同时启用，只有一个能进入状态判断
        EmergencyEvent event = baseMapper.selectForUpdate(id);
        if (event == null) {
            throw new BizException("应急事件不存在");
        }
        if (!EmergencyEvent.STATUS_DRAFT.equals(event.getStatus())) {
            throw new BizException("事件当前状态为" + statusText(event.getStatus()) + "，不能重复启用");
        }

        WindowGroup suspended = windowGroupMapper.selectById(event.getSuspendedGroupId());
        if (suspended == null) {
            throw new BizException("停办分组不存在或已删除，无法启用");
        }
        WindowGroup backup = windowGroupMapper.selectById(event.getBackupGroupId());
        if (backup == null) {
            throw new BizException("备用分组不存在或已删除，无法启用");
        }
        if (backup.getStatus() == null || backup.getStatus() != 1) {
            throw new BizException("备用分组已停用，启用已拒绝，未迁移任何设备");
        }
        if (event.getSuspendedGroupId().equals(event.getBackupGroupId())) {
            throw new BizException("备用分组不能与停办分组相同");
        }

        Long activeSameGroup = baseMapper.selectCount(new LambdaQueryWrapper<EmergencyEvent>()
                .eq(EmergencyEvent::getStatus, EmergencyEvent.STATUS_ACTIVE)
                .eq(EmergencyEvent::getSuspendedGroupId, event.getSuspendedGroupId()));
        if (activeSameGroup != null && activeSameGroup > 0) {
            throw new BizException("该停办分组已存在进行中的应急事件，不能重复启用");
        }

        List<Device> groupDevices = deviceMapper.selectList(new LambdaQueryWrapper<Device>()
                .eq(Device::getWindowGroupId, event.getSuspendedGroupId()));
        List<Device> onlineDevices = groupDevices.stream()
                .filter(d -> d.getStatus() != null && d.getStatus() == 1)
                .collect(Collectors.toList());
        List<Device> offlineDevices = groupDevices.stream()
                .filter(d -> d.getStatus() == null || d.getStatus() == 0)
                .collect(Collectors.toList());

        if (onlineDevices.isEmpty()) {
            throw new BizException("事件范围内没有可接管的在线设备，启用已拒绝，未迁移任何设备");
        }

        // 同一设备不能同时被两个进行中的事件接管（快照占用 + 设备归属双重校验）
        List<Long> onlineIds = onlineDevices.stream().map(Device::getId).collect(Collectors.toList());
        List<EmergencyEventDevice> heldSnapshots = eventDeviceMapper.selectList(new LambdaQueryWrapper<EmergencyEventDevice>()
                .in(EmergencyEventDevice::getDeviceId, onlineIds)
                .eq(EmergencyEventDevice::getTakeoverResult, EmergencyEventDevice.RESULT_TAKEN_OVER));
        List<String> heldByEvent = new ArrayList<>();
        for (EmergencyEventDevice held : heldSnapshots) {
            heldByEvent.add(held.getDeviceCode() + "(事件#" + held.getEventId() + ")");
        }
        List<String> heldByDevice = onlineDevices.stream()
                .filter(d -> d.getActiveEmergencyEventId() != null
                        && !id.equals(d.getActiveEmergencyEventId()))
                .map(d -> d.getDeviceCode() + "(事件#" + d.getActiveEmergencyEventId() + ")")
                .collect(Collectors.toList());
        List<String> conflictDevices = new ArrayList<>();
        conflictDevices.addAll(heldByEvent);
        heldByDevice.stream().filter(c -> !conflictDevices.contains(c)).forEach(conflictDevices::add);
        if (!conflictDevices.isEmpty()) {
            throw new BizException("设备 " + String.join("、", conflictDevices)
                    + " 正被其他进行中的应急事件接管，启用已拒绝，未迁移任何设备");
        }

        LocalDateTime now = LocalDateTime.now();
        int taken = 0;
        for (Device device : onlineDevices) {
            EmergencyEventDevice snapshot = new EmergencyEventDevice();
            snapshot.setEventId(id);
            snapshot.setDeviceId(device.getId());
            snapshot.setDeviceCode(device.getDeviceCode());
            snapshot.setDeviceName(device.getDeviceName());
            snapshot.setOriginalWindowGroupId(event.getSuspendedGroupId());
            snapshot.setOriginalWindowGroupName(suspended.getGroupName());
            snapshot.setTargetWindowGroupId(event.getBackupGroupId());
            snapshot.setTargetWindowGroupName(backup.getGroupName());
            snapshot.setDeviceStatus(1);
            snapshot.setTakeoverResult(EmergencyEventDevice.RESULT_TAKEN_OVER);
            eventDeviceMapper.insert(snapshot);

            // 原子条件更新：并发下若设备分组/归属已被改动，更新0行 -> 整体事务回滚
            int updated = deviceMapper.takeoverDevice(device.getId(),
                    event.getSuspendedGroupId(), event.getBackupGroupId(), id);
            if (updated == 0) {
                throw new BizException("设备 " + device.getDeviceCode()
                        + " 的分组状态已发生变化，启用失败，全部操作已回滚");
            }

            insertChangeLog(device.getDeviceCode(), event.getSuspendedGroupId(), suspended.getGroupName(),
                    event.getBackupGroupId(), backup.getGroupName(),
                    "应急接管：" + event.getReason(), event.getOperator(),
                    "EMERGENCY_TAKEOVER", id, device.getId());
            taken++;
        }

        // 离线设备不迁移，但逐台写入未接管清单，便于后续处置
        int notTaken = 0;
        for (Device device : offlineDevices) {
            EmergencyEventDevice snapshot = new EmergencyEventDevice();
            snapshot.setEventId(id);
            snapshot.setDeviceId(device.getId());
            snapshot.setDeviceCode(device.getDeviceCode());
            snapshot.setDeviceName(device.getDeviceName());
            snapshot.setOriginalWindowGroupId(event.getSuspendedGroupId());
            snapshot.setOriginalWindowGroupName(suspended.getGroupName());
            snapshot.setTargetWindowGroupId(event.getBackupGroupId());
            snapshot.setTargetWindowGroupName(backup.getGroupName());
            snapshot.setDeviceStatus(0);
            snapshot.setTakeoverResult(EmergencyEventDevice.RESULT_NOT_TAKEN_OFFLINE);
            eventDeviceMapper.insert(snapshot);
            notTaken++;
        }

        if (StringUtils.hasText(operator)) {
            event.setOperator(operator.trim());
        }
        event.setStatus(EmergencyEvent.STATUS_ACTIVE);
        event.setActivatedAt(now);
        event.setTakenCount(taken);
        event.setNotTakenCount(notTaken);
        event.setRestoredCount(0);
        event.setConflictCount(0);
        updateById(event);

        return getEventDetail(id);
    }

    @Override
    @Transactional
    public EmergencyEvent rollbackEvent(Long id, String operator) {
        EmergencyEvent event = baseMapper.selectForUpdate(id);
        if (event == null) {
            throw new BizException("应急事件不存在");
        }
        if (!EmergencyEvent.STATUS_ACTIVE.equals(event.getStatus())) {
            throw new BizException("事件当前状态为" + statusText(event.getStatus()) + "，只有进行中的事件可以回切");
        }

        List<EmergencyEventDevice> takenSnapshots = eventDeviceMapper.selectList(new LambdaQueryWrapper<EmergencyEventDevice>()
                .eq(EmergencyEventDevice::getEventId, id)
                .eq(EmergencyEventDevice::getTakeoverResult, EmergencyEventDevice.RESULT_TAKEN_OVER)
                .orderByAsc(EmergencyEventDevice::getId));

        LocalDateTime now = LocalDateTime.now();
        int restored = 0;
        int conflict = 0;
        String rollbackOperator = StringUtils.hasText(operator) ? operator.trim() : event.getOperator();

        for (EmergencyEventDevice snapshot : takenSnapshots) {
            // 接管前分组若已被删除，设备无家可回，按冲突保留处理，避免外键失败导致整次回切中断
            boolean originalGroupExists = snapshot.getOriginalWindowGroupId() == null
                    || windowGroupMapper.selectById(snapshot.getOriginalWindowGroupId()) != null;

            boolean restorable = originalGroupExists
                    && deviceMapper.restoreDevice(snapshot.getDeviceId(), event.getBackupGroupId(),
                            snapshot.getOriginalWindowGroupId(), id) == 1;

            if (restorable) {
                snapshot.setTakeoverResult(EmergencyEventDevice.RESULT_RESTORED);
                snapshot.setRestoredAt(now);
                insertChangeLog(snapshot.getDeviceCode(), event.getBackupGroupId(), snapshot.getTargetWindowGroupName(),
                        snapshot.getOriginalWindowGroupId(), snapshot.getOriginalWindowGroupName(),
                        "应急回切：" + event.getReason(), rollbackOperator,
                        "EMERGENCY_ROLLBACK", id, snapshot.getDeviceId());
                restored++;
            } else {
                // 设备已被人工调整到其他分组（或设备已删除/原分组已删除）：保留现状
                snapshot.setTakeoverResult(EmergencyEventDevice.RESULT_CONFLICT_KEPT);
                conflict++;
            }
            eventDeviceMapper.updateById(snapshot);
        }

        if (StringUtils.hasText(operator)) {
            event.setOperator(operator.trim());
        }
        event.setStatus(EmergencyEvent.STATUS_ROLLED_BACK);
        event.setRolledBackAt(now);
        event.setRestoredCount(restored);
        event.setConflictCount(conflict);
        updateById(event);

        return getEventDetail(id);
    }

    @Override
    @Transactional
    public EmergencyEvent confirmConflicts(Long id, String operator) {
        EmergencyEvent event = baseMapper.selectForUpdate(id);
        if (event == null) {
            throw new BizException("应急事件不存在");
        }
        if (!EmergencyEvent.STATUS_ROLLED_BACK.equals(event.getStatus())) {
            throw new BizException("只有已回切的事件可以确认冲突");
        }
        if (event.getConflictCount() == null || event.getConflictCount() == 0) {
            throw new BizException("该事件没有需要确认的冲突项");
        }
        if (event.getConflictConfirmed() != null && event.getConflictConfirmed() == 1) {
            throw new BizException("冲突已确认，不能重复确认");
        }

        event.setConflictConfirmed(1);
        event.setStatus(EmergencyEvent.STATUS_COMPLETED);
        event.setCompletedAt(LocalDateTime.now());
        if (StringUtils.hasText(operator)) {
            event.setOperator(operator.trim());
        }
        updateById(event);

        return getEventDetail(id);
    }

    @Override
    @Transactional
    public EmergencyEvent completeEvent(Long id, String operator) {
        EmergencyEvent event = baseMapper.selectForUpdate(id);
        if (event == null) {
            throw new BizException("应急事件不存在");
        }
        if (EmergencyEvent.STATUS_COMPLETED.equals(event.getStatus())) {
            throw new BizException("事件已完成，不能重复操作");
        }
        if (!EmergencyEvent.STATUS_ROLLED_BACK.equals(event.getStatus())) {
            throw new BizException("事件尚未回切，不能完成");
        }
        if (event.getConflictCount() != null && event.getConflictCount() > 0
                && (event.getConflictConfirmed() == null || event.getConflictConfirmed() == 0)) {
            throw new BizException("存在 " + event.getConflictCount()
                    + " 台冲突设备，必须先确认“保留人工调整”才能完成事件");
        }

        event.setStatus(EmergencyEvent.STATUS_COMPLETED);
        event.setCompletedAt(LocalDateTime.now());
        if (StringUtils.hasText(operator)) {
            event.setOperator(operator.trim());
        }
        updateById(event);

        return getEventDetail(id);
    }

    private List<EmergencyEventDevice> loadSnapshots(Long id) {
        return eventDeviceMapper.selectList(new LambdaQueryWrapper<EmergencyEventDevice>()
                .eq(EmergencyEventDevice::getEventId, id)
                .orderByAsc(EmergencyEventDevice::getId));
    }

    private void insertChangeLog(String deviceCode, Long oldGroupId, String oldGroupName,
                                 Long newGroupId, String newGroupName, String reason, String operator,
                                 String changeType, Long eventId, Long deviceId) {
        WindowChangeLog log = new WindowChangeLog();
        log.setDeviceId(deviceId);
        log.setDeviceCode(deviceCode);
        log.setOldWindowGroupId(oldGroupId);
        log.setOldWindowGroupName(oldGroupName);
        log.setNewWindowGroupId(newGroupId);
        log.setNewWindowGroupName(newGroupName);
        log.setChangeReason(reason);
        log.setOperator(operator);
        log.setChangeType(changeType);
        log.setEmergencyEventId(eventId);
        windowChangeLogMapper.insert(log);
    }

    private String statusText(String status) {
        switch (status) {
            case EmergencyEvent.STATUS_DRAFT: return "待启用";
            case EmergencyEvent.STATUS_ACTIVE: return "进行中";
            case EmergencyEvent.STATUS_ROLLED_BACK: return "已回切";
            case EmergencyEvent.STATUS_COMPLETED: return "已完成";
            default: return status;
        }
    }
}
