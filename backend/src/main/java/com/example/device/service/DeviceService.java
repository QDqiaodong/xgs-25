package com.example.device.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.device.entity.Device;

import java.util.List;
import java.util.Map;

public interface DeviceService extends IService<Device> {

    Device getDeviceWithTags(Long id);

    List<Device> getDevicesWithTags(Map<String, Object> params);

    List<Device> getDevicesByTagId(Long tagId);

    boolean saveDevice(Device device);

    boolean updateDevice(Device device);
}