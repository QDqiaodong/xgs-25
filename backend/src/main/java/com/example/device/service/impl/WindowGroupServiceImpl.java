package com.example.device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.device.entity.WindowGroup;
import com.example.device.mapper.WindowGroupMapper;
import com.example.device.service.WindowGroupService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WindowGroupServiceImpl extends ServiceImpl<WindowGroupMapper, WindowGroup> implements WindowGroupService {

    @Override
    public List<WindowGroup> getAllEnabled() {
        LambdaQueryWrapper<WindowGroup> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WindowGroup::getStatus, 1);
        wrapper.orderByAsc(WindowGroup::getSortOrder);
        return list(wrapper);
    }
}