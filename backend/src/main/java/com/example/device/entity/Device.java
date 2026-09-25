package com.example.device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("t_device")
public class Device {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String deviceCode;

    private String deviceName;

    private String screenSpec;

    private String hallName;

    private Long windowGroupId;

    private String hardwareSpec;

    private Integer status;

    private Long activeEmergencyEventId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String windowGroupName;

    @TableField(exist = false)
    private String activeEmergencyEventName;

    @TableField(exist = false)
    private List<BusinessTag> tags;
}