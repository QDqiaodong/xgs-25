package com.example.device.dto;

import lombok.Data;

/**
 * 启用前预检：停办分组内在线/离线设备数量，供创建页面提示。
 */
@Data
public class EmergencyPreviewVO {

    private Long stopWindowGroupId;

    private String stopWindowGroupName;

    /** 停办分组内在线设备数（可接管） */
    private Integer onlineCount;

    /** 停办分组内离线设备数（不会被迁移，将列入未接管清单） */
    private Integer offlineCount;
}
