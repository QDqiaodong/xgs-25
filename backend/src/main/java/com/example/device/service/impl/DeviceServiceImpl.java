package com.example.device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.device.dto.DeviceEmergencyInfo;
import com.example.device.entity.BusinessTag;
import com.example.device.entity.Device;
import com.example.device.entity.DeviceTag;
import com.example.device.entity.WindowGroup;
import com.example.device.mapper.BusinessTagMapper;
import com.example.device.mapper.DeviceMapper;
import com.example.device.mapper.DeviceTagMapper;
import com.example.device.mapper.EmergencyDeviceMapper;
import com.example.device.mapper.WindowGroupMapper;
import com.example.device.service.DeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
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
    private EmergencyDeviceMapper emergencyDeviceMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String HARDWARE_SPEC_CACHE_KEY = "hardware:spec:template:";

    @Override
    public Device getDeviceWithTags(Long id) {
        Device device = getById(id);
        if (device != null) {
            device.setTags(getTagsByDeviceId(id));
            fillGroupNames(List.of(device));
            fillEmergencyInfo(List.of(device));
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

        devices.forEach(device -> device.setTags(getTagsByDeviceId(device.getId())));
        fillGroupNames(devices);
        fillEmergencyInfo(devices);

        return devices;
    }

    @Override
    public List<Device> getDevicesByTagId(Long tagId) {
        List<Device> devices = baseMapper.selectByTagId(tagId);
        devices.forEach(device -> device.setTags(getTagsByDeviceId(device.getId())));
        // selectByTagId 已联表带出 windowGroupName，仅补充应急接管状态
        fillEmergencyInfo(devices);
        return devices;
    }

    @Override
    @Transactional
    public boolean saveDevice(Device device) {
        boolean saved = save(device);
        if (saved) {
            cacheHardwareSpec(device);
        }
        return saved;
    }

    @Override
    @Transactional
    public boolean updateDevice(Device device) {
        // 窗口分组归属只能通过“变更窗口”流程调整（会写台账，并与应急接管联动校验），
        // 通用设备编辑不得携带 windowGroupId，避免应急期间静默覆盖设备分组与接管快照。
        device.setWindowGroupId(null);
        boolean updated = updateById(device);
        if (updated) {
            cacheHardwareSpec(device);
        }
        return updated;
    }

    /**
     * 批量填充窗口分组名称（历史展示之外的常规名称解析）。
     */
    private void fillGroupNames(List<Device> devices) {
        List<Long> groupIds = devices.stream()
                .map(Device::getWindowGroupId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        if (groupIds.isEmpty()) {
            return;
        }
        Map<Long, String> nameMap = windowGroupMapper.selectBatchIds(groupIds).stream()
                .collect(Collectors.toMap(WindowGroup::getId, WindowGroup::getGroupName, (a, b) -> a));
        devices.forEach(d -> {
            if (d.getWindowGroupId() != null) {
                d.setWindowGroupName(nameMap.get(d.getWindowGroupId()));
            }
        });
    }

    /**
     * 批量填充应急接管状态，设备列表据此标识“应急接管中/待回切确认”。
     */
    private void fillEmergencyInfo(List<Device> devices) {
        List<Long> deviceIds = devices.stream().map(Device::getId).collect(Collectors.toList());
        if (deviceIds.isEmpty()) {
            return;
        }
        Map<Long, DeviceEmergencyInfo> infoMap = emergencyDeviceMapper
                .selectEmergencyInfoByDeviceIds(deviceIds).stream()
                .collect(Collectors.toMap(DeviceEmergencyInfo::getDeviceId, Function.identity(),
                        // 一台设备只展示一个应急标识：接管中 > 待确认 > 未接管
                        (a, b) -> statusRank(a.getEmergencyStatus()) <= statusRank(b.getEmergencyStatus()) ? a : b));
        devices.forEach(d -> {
            DeviceEmergencyInfo info = infoMap.get(d.getId());
            if (info != null) {
                d.setEmergencyStatus(info.getEmergencyStatus());
                d.setEmergencyEventId(info.getEmergencyEventId());
                d.setEmergencyEventNo(info.getEmergencyEventNo());
                d.setEmergencyStopGroupName(info.getEmergencyStopGroupName());
            }
            // 无进行中事件时 emergencyStatus 保持 null（前端按无应急标识展示）
        });
    }

    private int statusRank(String status) {
        if ("TAKEN_OVER".equals(status)) return 1;
        if ("CONFLICT_PENDING".equals(status)) return 2;
        return 3;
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

    private void cacheHardwareSpec(Device device) {
        if (device.getHardwareSpec() != null && !device.getHardwareSpec().isEmpty()) {
            String cacheKey = HARDWARE_SPEC_CACHE_KEY + device.getId();
            redisTemplate.opsForValue().set(cacheKey, device.getHardwareSpec(), 7, TimeUnit.DAYS);
        }
    }
}
