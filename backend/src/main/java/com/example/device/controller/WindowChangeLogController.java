package com.example.device.controller;

import com.example.device.common.BusinessException;
import com.example.device.common.EmergencyConstants;
import com.example.device.common.Result;
import com.example.device.dto.ManualChangeResult;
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
    public Result<ManualChangeResult> changeWindowGroup(@RequestBody Map<String, Object> params) {
        if (params.get("deviceId") == null) {
            throw new BusinessException("deviceId不能为空");
        }
        Long deviceId = ((Number) params.get("deviceId")).longValue();
        Long newWindowGroupId = params.get("newWindowGroupId") != null
                ? ((Number) params.get("newWindowGroupId")).longValue() : null;
        String changeReason = (String) params.get("changeReason");
        String operator = (String) params.get("operator");
        boolean force = Boolean.TRUE.equals(params.get("force"));

        ManualChangeResult result =
                windowChangeLogService.changeWindowGroup(deviceId, newWindowGroupId, changeReason, operator, force);
        if (Boolean.TRUE.equals(result.getNeedConfirm())) {
            return Result.error(EmergencyConstants.CODE_NEED_CONFIRM, result.getWarning());
        }
        return Result.success("变更成功", result);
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
