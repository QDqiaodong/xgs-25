package com.example.device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_window_change_log")
public class WindowChangeLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long deviceId;

    private String deviceCode;

    private Long oldWindowGroupId;

    private String oldWindowGroupName;

    private Long newWindowGroupId;

    private String newWindowGroupName;

    private String changeReason;

    private String operator;

    /** NORMAL 普通变更 / EMERGENCY_TAKEOVER 应急接管 / EMERGENCY_ROLLBACK 应急回切 / MANUAL_EVENT 事件期间人工调整 */
    private String changeType;

    private Long emergencyEventId;

    private String emergencyEventNo;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
