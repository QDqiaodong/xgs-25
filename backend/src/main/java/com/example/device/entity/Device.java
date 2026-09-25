package com.example.device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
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

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String windowGroupName;

    @TableField(exist = false)
    private List<BusinessTag> tags;

    // ====== 应急接管状态（查询时补充，不入库） ======

    /** TAKEN_OVER 接管中 / CONFLICT_PENDING 待回切确认 / NONE 无（null 也表示无） */
    @TableField(exist = false)
    private String emergencyStatus;

    @TableField(exist = false)
    private Long emergencyEventId;

    @TableField(exist = false)
    private String emergencyEventNo;

    @TableField(exist = false)
    private String emergencyStopGroupName;
}
