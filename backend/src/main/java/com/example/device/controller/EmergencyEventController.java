package com.example.device.controller;

import com.example.device.common.Result;
import com.example.device.entity.EmergencyEvent;
import com.example.device.service.EmergencyEventService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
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

    @PostMapping
    public Result<EmergencyEvent> create(@RequestBody EmergencyEvent event) {
        EmergencyEvent created = emergencyEventService.createEvent(event);
        return Result.success("创建成功", created);
    }

    @GetMapping("/{id}")
    public Result<EmergencyEvent> detail(@PathVariable Long id) {
        return Result.success(emergencyEventService.getEventDetail(id));
    }

    @PostMapping("/{id}/activate")
    public Result<EmergencyEvent> activate(@PathVariable Long id,
                                           @RequestBody(required = false) Map<String, Object> body) {
        EmergencyEvent event = emergencyEventService.activateEvent(id, readOperator(body));
        return Result.success("启用成功", event);
    }

    @PostMapping("/{id}/rollback")
    public Result<EmergencyEvent> rollback(@PathVariable Long id,
                                           @RequestBody(required = false) Map<String, Object> body) {
        EmergencyEvent event = emergencyEventService.rollbackEvent(id, readOperator(body));
        return Result.success("回切完成", event);
    }

    @PostMapping("/{id}/confirm-conflicts")
    public Result<EmergencyEvent> confirmConflicts(@PathVariable Long id,
                                                   @RequestBody(required = false) Map<String, Object> body) {
        EmergencyEvent event = emergencyEventService.confirmConflicts(id, readOperator(body));
        return Result.success("已确认保留人工调整，事件完成", event);
    }

    @PostMapping("/{id}/complete")
    public Result<EmergencyEvent> complete(@PathVariable Long id,
                                           @RequestBody(required = false) Map<String, Object> body) {
        EmergencyEvent event = emergencyEventService.completeEvent(id, readOperator(body));
        return Result.success("事件已完成", event);
    }

    private String readOperator(Map<String, Object> body) {
        if (body == null) {
            return null;
        }
        Object operator = body.get("operator");
        if (operator != null && StringUtils.hasText(operator.toString())) {
            return operator.toString();
        }
        return null;
    }
}
