package com.example.device.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("t_device_tag")
public class DeviceTag {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long deviceId;

    private Long tagId;

    private LocalDateTime createdAt;
}