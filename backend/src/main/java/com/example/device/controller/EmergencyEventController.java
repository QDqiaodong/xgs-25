package com.example.device.controller;

import com.example.device.common.Result;
import com.example.device.dto.EmergencyEventCreateRequest;
import com.example.device.dto.EmergencyPreviewVO;
import com.example.device.entity.EmergencyDevice;
import com.example.device.entity.EmergencyEvent;
import com.example.device.service.EmergencyEventService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/emergency-event")
public class EmergencyEventController {

    @Autowired
    private EmergencyEventService emergencyEventService;

    @GetMapping("/list")
    public Result<List<EmergencyEvent>> list(@RequestParam(required = false) Map<String, Object> params) {
        return Result.success(emergencyEventService.listEvents(params));
    }

    @GetMapping("/preview")
    public Result<EmergencyPreviewVO> preview(@RequestParam Long stopWindowGroupId) {
        return Result.success(emergencyEventService.preview(stopWindowGroupId));
    }

    @PostMapping
    public Result<EmergencyEvent> create(@RequestBody EmergencyEventCreateRequest request) {
        return Result.success("应急事件创建成功", emergencyEventService.createEvent(request));
    }

    @GetMapping("/{id}")
    public Result<EmergencyEvent> detail(@PathVariable Long id) {
        return Result.success(emergencyEventService.getDetail(id));
    }

    @GetMapping("/{id}/devices")
    public Result<List<EmergencyDevice>> devices(@PathVariable Long id) {
        return Result.success(emergencyEventService.getEventDevices(id));
    }

    @PostMapping("/{id}/activate")
    public Result<EmergencyEvent> activate(@PathVariable Long id,
                                           @RequestBody(required = false) Map<String, Object> body) {
        String operator = body != null ? (String) body.get("operator") : null;
        EmergencyEvent event = emergencyEventService.activate(id, operator);
        return Result.success(
                "应急接管已启用：成功接管 " + event.getTakeoverCount() + " 台，离线未接管 "
                        + event.getNotTakeoverCount() + " 台",
                event);
    }

    @PostMapping("/{id}/rollback")
    public Result<EmergencyEvent> rollback(@PathVariable Long id,
                                           @RequestBody(required = false) Map<String, Object> body) {
        String operator = body != null ? (String) body.get("operator") : null;
        EmergencyEvent event = emergencyEventService.rollback(id, operator);
        String message;
        if ("CONFIRMING".equals(event.getStatus())) {
            message = "回切完成：已恢复 " + event.getRestoredCount() + " 台，"
                    + event.getConflictCount() + " 台事件期间被人工调整，需确认「保留人工调整」后事件才完成";
        } else {
            message = "回切完成：已恢复 " + event.getRestoredCount() + " 台，事件已完成";
        }
        return Result.success(message, event);
    }

    @PostMapping("/{id}/confirm")
    public Result<EmergencyEvent> confirm(@PathVariable Long id,
                                          @RequestBody(required = false) Map<String, Object> body) {
        String operator = body != null ? (String) body.get("operator") : null;
        return Result.success("已确认保留人工调整，事件完成", emergencyEventService.confirmRetain(id, operator));
    }

    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        emergencyEventService.deletePendingEvent(id);
        return Result.success("待启用事件已删除");
    }
}
