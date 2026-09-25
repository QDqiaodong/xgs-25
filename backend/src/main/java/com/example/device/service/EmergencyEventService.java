package com.example.device.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.device.dto.EmergencyEventCreateRequest;
import com.example.device.dto.EmergencyPreviewVO;
import com.example.device.entity.EmergencyDevice;
import com.example.device.entity.EmergencyEvent;

import java.util.List;
import java.util.Map;

public interface EmergencyEventService extends IService<EmergencyEvent> {

    EmergencyPreviewVO preview(Long stopWindowGroupId);

    EmergencyEvent createEvent(EmergencyEventCreateRequest request);

    /**
     * 启用应急接管：整事务一次性迁移在线设备；任一前置条件不满足则整体回滚。
     */
    EmergencyEvent activate(Long eventId, String operator);

    /**
     * 回切：仅恢复仍在备用分组且未被人工调整的设备；冲突项保留现状，事件进入待确认。
     * 无冲突时直接完成事件。
     */
    EmergencyEvent rollback(Long eventId, String operator);

    /**
     * 确认“保留人工调整”，完成事件。存在冲突且未确认时不得完成。
     */
    EmergencyEvent confirmRetain(Long eventId, String operator);

    List<EmergencyEvent> listEvents(Map<String, Object> params);

    EmergencyEvent getDetail(Long eventId);

    List<EmergencyDevice> getEventDevices(Long eventId);

    boolean deletePendingEvent(Long eventId);
}
