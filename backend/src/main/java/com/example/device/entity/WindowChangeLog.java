package com.example.device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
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

    private String changeType;

    private Long emergencyEventId;

    private LocalDateTime createdAt;
}