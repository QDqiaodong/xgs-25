package com.example.device.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.device.entity.WindowChangeLog;

import java.util.List;
import java.util.Map;

public interface WindowChangeLogService extends IService<WindowChangeLog> {

    boolean changeWindowGroup(Long deviceId, Long newWindowGroupId, String changeReason, String operator);

    List<WindowChangeLog> getLogsByDeviceId(Long deviceId);

    List<WindowChangeLog> getLogs(Map<String, Object> params);
}