package com.example.device.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.device.entity.WindowGroup;

import java.util.List;

public interface WindowGroupService extends IService<WindowGroup> {

    List<WindowGroup> getAllEnabled();
}