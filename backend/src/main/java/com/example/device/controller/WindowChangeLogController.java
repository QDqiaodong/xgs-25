package com.example.device.controller;

import com.example.device.common.Result;
import com.example.device.entity.WindowChangeLog;
import com.example.device.service.WindowChangeLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/window-change-log")
public class WindowChangeLogController {

    @Autowired
    private WindowChangeLogService windowChangeLogService;

    @PostMapping("/change")
    public Result<String> changeWindowGroup(@RequestBody Map<String, Object> params) {
        Long deviceId = ((Number) params.get("deviceId")).longValue();
        Long newWindowGroupId = params.get("newWindowGroupId") != null ? ((Number) params.get("newWindowGroupId")).longValue() : null;
        String changeReason = (String) params.get("changeReason");
        String operator = (String) params.get("operator");
        
        boolean success = windowChangeLogService.changeWindowGroup(deviceId, newWindowGroupId, changeReason, operator);
        if (success) {
            return Result.success("变更成功");
        }
        return Result.error("变更失败");
    }

    @GetMapping("/list")
    public Result<List<WindowChangeLog>> getLogs(@RequestParam(required = false) Map<String, Object> params) {
        List<WindowChangeLog> logs = windowChangeLogService.getLogs(params);
        return Result.success(logs);
    }

    @GetMapping("/byDevice/{deviceId}")
    public Result<List<WindowChangeLog>> getLogsByDeviceId(@PathVariable Long deviceId) {
        List<WindowChangeLog> logs = windowChangeLogService.getLogsByDeviceId(deviceId);
        return Result.success(logs);
    }
}