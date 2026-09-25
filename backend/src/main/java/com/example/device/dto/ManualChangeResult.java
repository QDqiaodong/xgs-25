package com.example.device.dto;

import lombok.Data;

/**
 * 普通单台窗口变更结果。当设备处于进行中的应急接管时，
 * 后端拒绝静默执行并返回 needConfirm，前端须二次确认（force=true）后才能继续。
 */
@Data
public class ManualChangeResult {

    private Boolean success;

    private Boolean needConfirm;

    private String warning;

    private Long emergencyEventId;

    private String emergencyEventNo;
}
