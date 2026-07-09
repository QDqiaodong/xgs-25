package com.example.device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.device.entity.BusinessTag;
import com.example.device.entity.Device;
import com.example.device.entity.DeviceTag;
import com.example.device.mapper.BusinessTagMapper;
import com.example.device.mapper.DeviceMapper;
import com.example.device.mapper.DeviceTagMapper;
import com.example.device.service.DeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class DeviceServiceImpl extends ServiceImpl<DeviceMapper, Device> implements DeviceService {

    @Autowired
    private DeviceTagMapper deviceTagMapper;

    @Autowired
    private BusinessTagMapper businessTagMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String HARDWARE_SPEC_CACHE_KEY = "hardware:spec:template:";

    @Override
    public Device getDeviceWithTags(Long id) {
        Device device = getById(id);
        if (device != null) {
            device.setTags(getTagsByDeviceId(id));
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
        
        return devices;
    }

    @Override
    public List<Device> getDevicesByTagId(Long tagId) {
        List<Device> devices = baseMapper.selectByTagId(tagId);
        devices.forEach(device -> {
            device.setTags(getTagsByDeviceId(device.getId()));
        });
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
        boolean updated = updateById(device);
        if (updated) {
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

    private void cacheHardwareSpec(Device device) {
        if (device.getHardwareSpec() != null && !device.getHardwareSpec().isEmpty()) {
            String cacheKey = HARDWARE_SPEC_CACHE_KEY + device.getId();
            redisTemplate.opsForValue().set(cacheKey, device.getHardwareSpec(), 7, TimeUnit.DAYS);
        }
    }
}