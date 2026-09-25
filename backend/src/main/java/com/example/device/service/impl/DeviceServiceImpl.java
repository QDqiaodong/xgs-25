package com.example.device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.device.entity.BusinessTag;
import com.example.device.entity.Device;
import com.example.device.entity.DeviceTag;
import com.example.device.entity.EmergencyEvent;
import com.example.device.entity.WindowGroup;
import com.example.device.mapper.BusinessTagMapper;
import com.example.device.mapper.DeviceMapper;
import com.example.device.mapper.DeviceTagMapper;
import com.example.device.mapper.EmergencyEventMapper;
import com.example.device.mapper.WindowGroupMapper;
import com.example.device.service.DeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class DeviceServiceImpl extends ServiceImpl<DeviceMapper, Device> implements DeviceService {

    @Autowired
    private DeviceTagMapper deviceTagMapper;

    @Autowired
    private BusinessTagMapper businessTagMapper;

    @Autowired
    private WindowGroupMapper windowGroupMapper;

    @Autowired
    private EmergencyEventMapper emergencyEventMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String HARDWARE_SPEC_CACHE_KEY = "hardware:spec:template:";

    @Override
    public Device getDeviceWithTags(Long id) {
        Device device = getById(id);
        if (device != null) {
            device.setTags(getTagsByDeviceId(id));
            fillGroupAndEmergencyInfo(Collections.singletonList(device));
            cacheHardwareSpec(device);
        }
        return device;
    }

    @Override
    public List<Device> getDevicesWithTags(Map<String, Object> params) {
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();

        if (params.containsKey("deviceCode")) {
            wrapper.like(Device::getDeviceCode, params.get("deviceCode"));
        }
        if (params.containsKey("hallName")) {
            wrapper.eq(Device::getHallName, params.get("hallName"));
        }
        if (params.containsKey("windowGroupId")) {
            wrapper.eq(Device::getWindowGroupId, params.get("windowGroupId"));
        }
        if (params.containsKey("status")) {
            wrapper.eq(Device::getStatus, params.get("status"));
        }

        wrapper.orderByDesc(Device::getCreatedAt);
        List<Device> devices = list(wrapper);

        devices.forEach(device -> {
            device.setTags(getTagsByDeviceId(device.getId()));
        });
        fillGroupAndEmergencyInfo(devices);

        return devices;
    }

    @Override
    public List<Device> getDevicesByTagId(Long tagId) {
        List<Device> devices = baseMapper.selectByTagId(tagId);
        devices.forEach(device -> {
            device.setTags(getTagsByDeviceId(device.getId()));
        });
        fillGroupAndEmergencyInfo(devices);
        return devices;
    }

    @Override
    @Transactional
    public boolean saveDevice(Device device) {
        // 新增设备不允许直接带入应急事件归属
        device.setActiveEmergencyEventId(null);
        boolean saved = save(device);
        if (saved) {
            cacheHardwareSpec(device);
        }
        return saved;
    }

    @Override
    @Transactional
    public boolean updateDevice(Device device) {
        Device existing = getById(device.getId());
        if (existing == null) {
            return false;
        }
        boolean groupChanged = !Objects.equals(existing.getWindowGroupId(), device.getWindowGroupId());

        // 应急事件归属只能由应急启用/回切流程维护，普通编辑不得直接写入
        device.setActiveEmergencyEventId(null);
        boolean updated = updateById(device);
        if (updated) {
            // 人工把设备调出当前分组即视为人工调整，解除事件占用（回切时将按冲突保留处理）
            if (groupChanged && existing.getActiveEmergencyEventId() != null) {
                baseMapper.clearEmergencyHold(device.getId());
            }
            cacheHardwareSpec(device);
        }
        return updated;
    }

    private List<BusinessTag> getTagsByDeviceId(Long deviceId) {
        LambdaQueryWrapper<DeviceTag> tagWrapper = new LambdaQueryWrapper<>();
        tagWrapper.eq(DeviceTag::getDeviceId, deviceId);
        List<DeviceTag> deviceTags = deviceTagMapper.selectList(tagWrapper);

        List<BusinessTag> tags = new ArrayList<>();
        deviceTags.forEach(dt -> {
            BusinessTag tag = businessTagMapper.selectById(dt.getTagId());
            if (tag != null) {
                tags.add(tag);
            }
        });

        return tags;
    }

    /**
     * 批量补全窗口分组名称与应急事件名称快照，
     * 设备列表据此标识哪些设备正处于应急接管中。
     */
    private void fillGroupAndEmergencyInfo(List<Device> devices) {
        if (devices.isEmpty()) {
            return;
        }
        Map<Long, String> groupNames = loadGroupNames(devices.stream()
                .map(Device::getWindowGroupId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));
        Map<Long, String> eventNames = loadEventNames(devices.stream()
                .map(Device::getActiveEmergencyEventId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));

        devices.forEach(device -> {
            if (device.getWindowGroupId() != null) {
                device.setWindowGroupName(groupNames.get(device.getWindowGroupId()));
            }
            if (device.getActiveEmergencyEventId() != null) {
                device.setActiveEmergencyEventName(eventNames.get(device.getActiveEmergencyEventId()));
            }
        });
    }

    private Map<Long, String> loadGroupNames(Set<Long> groupIds) {
        if (groupIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> result = new HashMap<>();
        windowGroupMapper.selectBatchIds(groupIds)
                .forEach(group -> result.put(group.getId(), group.getGroupName()));
        return result;
    }

    private Map<Long, String> loadEventNames(Collection<Long> eventIds) {
        if (eventIds == null || eventIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, String> result = new HashMap<>();
        emergencyEventMapper.selectBatchIds(eventIds)
                .forEach(event -> result.put(event.getId(), event.getEventName()));
        return result;
    }

    private void cacheHardwareSpec(Device device) {
        if (device.getHardwareSpec() != null && !device.getHardwareSpec().isEmpty()) {
            String cacheKey = HARDWARE_SPEC_CACHE_KEY + device.getId();
            redisTemplate.opsForValue().set(cacheKey, device.getHardwareSpec(), 7, TimeUnit.DAYS);
        }
    }
}
