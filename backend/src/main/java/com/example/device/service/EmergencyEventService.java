package com.example.device.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.device.entity.EmergencyEvent;

import java.util.List;
import java.util.Map;

public interface EmergencyEventService extends IService<EmergencyEvent> {

    List<EmergencyEvent> listEvents(Map<String, Object> params);

    EmergencyEvent createEvent(EmergencyEvent event);

    EmergencyEvent getEventDetail(Long id);

    /**
     * 启用事件：把停办分组内全部在线设备一次性接管到备用分组。
     * 校验失败或任一设备迁移失败时整体回滚，不留中间状态。
     */
    EmergencyEvent activateEvent(Long id, String operator);

    /**
     * 回切：仅恢复仍在本事件备用分组且未被人工调整的设备；
     * 被人工调整的设备保留现状并标记为冲突。
     */
    EmergencyEvent rollbackEvent(Long id, String operator);

    /**
     * 确认保留人工调整结果，随后事件置为已完成。
     */
    EmergencyEvent confirmConflicts(Long id, String operator);

    /**
     * 完成事件：无冲突直接完成；有冲突必须先确认。
     */
    EmergencyEvent completeEvent(Long id, String operator);
}
