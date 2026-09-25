package com.example.device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 应急事件逐台设备快照。
 * 启用时按设备写入，全程不可被普通窗口变更覆盖，回切时仅更新结果状态。
 */
@Data
@TableName("t_emergency_event_device")
public class EmergencyEventDevice {

    /** 已接管：在线设备已一次性迁移到备用分组 */
    public static final String RESULT_TAKEN_OVER = "TAKEN_OVER";
    /** 离线未接管：启用时设备离线，未迁移，列入未接管清单 */
    public static final String RESULT_NOT_TAKEN_OFFLINE = "NOT_TAKEN_OFFLINE";
    /** 已恢复：回切时设备仍在备用分组且未被人工调整，已迁回接管前分组 */
    public static final String RESULT_RESTORED = "RESTORED";
    /** 冲突保留：事件期间被人工调整，回切保留现状，需人工确认 */
    public static final String RESULT_CONFLICT_KEPT = "CONFLICT_KEPT";

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long eventId;

    private Long deviceId;

    private String deviceCode;

    private String deviceName;

    private Long originalWindowGroupId;

    private String originalWindowGroupName;

    private Long targetWindowGroupId;

    private String targetWindowGroupName;

    /** 启用瞬间的设备在线状态：0离线，1在线 */
    private Integer deviceStatus;

    private String takeoverResult;

    private LocalDateTime restoredAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
