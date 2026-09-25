package com.example.device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_emergency_event")
public class EmergencyEvent {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String eventNo;

    private Long stopWindowGroupId;

    private String stopWindowGroupName;

    private Long backupWindowGroupId;

    private String backupWindowGroupName;

    private String startReason;

    private String operator;

    /** PENDING 待启用 / ACTIVE 进行中 / CONFIRMING 待确认冲突 / COMPLETED 已完成 */
    private String status;

    private Integer takeoverCount;

    private Integer notTakeoverCount;

    private Integer restoredCount;

    private Integer conflictCount;

    private Integer retainManualConfirmed;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime activatedAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime rolledBackAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime completedAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
