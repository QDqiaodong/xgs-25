package com.example.device.dto;

import lombok.Data;

/**
 * 设备在应急事件中的归属信息，用于设备列表识别“是否处于应急接管中”。
 * emergencyStatus：
 *  TAKEN_OVER       接管中（事件 ACTIVE，设备仍在备用分组）
 *  CONFLICT_PENDING 待回切确认（事件 CONFIRMING）
 */
@Data
public class DeviceEmergencyInfo {

    private Long deviceId;

    private String emergencyStatus;

    private Long emergencyEventId;

    private String emergencyEventNo;

    private String emergencyStopGroupName;
}
