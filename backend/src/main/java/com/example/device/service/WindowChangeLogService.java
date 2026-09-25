package com.example.device.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.device.dto.ManualChangeResult;
import com.example.device.entity.WindowChangeLog;

import java.util.List;
import java.util.Map;

public interface WindowChangeLogService extends IService<WindowChangeLog> {

    /**
     * 普通单台窗口变更。设备处于进行中的应急事件且未显式 force 时，拒绝执行并返回需确认信息，
     * 避免静默覆盖应急接管快照；force=true 后按“事件期间人工调整”记录台账。
     */
    ManualChangeResult changeWindowGroup(Long deviceId, Long newWindowGroupId, String changeReason,
                                         String operator, boolean force);

    List<WindowChangeLog> getLogsByDeviceId(Long deviceId);

    List<WindowChangeLog> getLogs(Map<String, Object> params);
}
