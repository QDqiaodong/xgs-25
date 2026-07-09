package com.example.device.controller;

import com.example.device.common.Result;
import com.example.device.entity.Device;
import com.example.device.service.DeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/device")
public class DeviceController {

    @Autowired
    private DeviceService deviceService;

    @GetMapping("/list")
    public Result<List<Device>> getDeviceList(@RequestParam(required = false) Map<String, Object> params) {
        List<Device> devices = deviceService.getDevicesWithTags(params);
        return Result.success(devices);
    }

    @GetMapping("/{id}")
    public Result<Device> getDeviceById(@PathVariable Long id) {
        Device device = deviceService.getDeviceWithTags(id);
        return Result.success(device);
    }

    @GetMapping("/byTag/{tagId}")
    public Result<List<Device>> getDevicesByTag(@PathVariable Long tagId) {
        List<Device> devices = deviceService.getDevicesByTagId(tagId);
        return Result.success(devices);
    }

    @PostMapping
    public Result<Device> createDevice(@RequestBody Device device) {
        boolean saved = deviceService.saveDevice(device);
        if (saved) {
            return Result.success("创建成功", device);
        }
        return Result.error("创建失败");
    }

    @PutMapping
    public Result<Device> updateDevice(@RequestBody Device device) {
        boolean updated = deviceService.updateDevice(device);
        if (updated) {
            return Result.success("更新成功", device);
        }
        return Result.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<String> deleteDevice(@PathVariable Long id) {
        boolean deleted = deviceService.removeById(id);
        if (deleted) {
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }
}