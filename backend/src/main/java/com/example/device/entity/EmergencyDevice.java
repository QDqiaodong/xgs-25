package com.example.device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_emergency_device")
public class EmergencyDevice {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long emergencyEventId;

    private Long deviceId;

    private String deviceCode;

    private String deviceName;

    private Long originGroupId;

    private String originGroupName;

    private Long backupGroupId;

    private String backupGroupName;

    private Long currentGroupId;

    private String currentGroupName;

    /** NOT_TAKEOVER 未接管 / TAKEOVER 接管成功 / RESTORED 已恢复 / CONFLICT 冲突保留 */
    private String result;

    private String remark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    /** 设备当前在线状态：0离线，1在线（联表补充，不入库） */
    @TableField(exist = false)
    private Integer deviceStatus;
}
