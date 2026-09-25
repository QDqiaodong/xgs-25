package com.example.device.dto;

import lombok.Data;

@Data
public class EmergencyEventCreateRequest {

    private Long stopWindowGroupId;

    private Long backupWindowGroupId;

    private String startReason;

    private String operator;
}
