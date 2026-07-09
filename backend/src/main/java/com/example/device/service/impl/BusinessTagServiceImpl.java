package com.example.device.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.device.entity.BusinessTag;
import com.example.device.entity.DeviceTag;
import com.example.device.mapper.BusinessTagMapper;
import com.example.device.mapper.DeviceTagMapper;
import com.example.device.service.BusinessTagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class BusinessTagServiceImpl extends ServiceImpl<BusinessTagMapper, BusinessTag> implements BusinessTagService {

    @Autowired
    private DeviceTagMapper deviceTagMapper;

    @Override
    public List<BusinessTag> getAllEnabled() {
        LambdaQueryWrapper<BusinessTag> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BusinessTag::getStatus, 1);
        wrapper.orderByAsc(BusinessTag::getSortOrder);
        return list(wrapper);
    }

    @Override
    public List<BusinessTag> getTagsByDeviceId(Long deviceId) {
        LambdaQueryWrapper<DeviceTag> tagWrapper = new LambdaQueryWrapper<>();
        tagWrapper.eq(DeviceTag::getDeviceId, deviceId);
        List<DeviceTag> deviceTags = deviceTagMapper.selectList(tagWrapper);
        
        List<BusinessTag> tags = new ArrayList<>();
        deviceTags.forEach(dt -> {
            BusinessTag tag = baseMapper.selectById(dt.getTagId());
            if (tag != null) {
                tags.add(tag);
            }
        });
        
        return tags;
    }

    @Override
    @Transactional
    public boolean bindTags(Long deviceId, List<Long> tagIds) {
        deviceTagMapper.deleteByDeviceId(deviceId);
        
        tagIds.forEach(tagId -> {
            DeviceTag deviceTag = new DeviceTag();
            deviceTag.setDeviceId(deviceId);
            deviceTag.setTagId(tagId);
            deviceTagMapper.insert(deviceTag);
        });
        
        return true;
    }

    @Override
    @Transactional
    public boolean unbindTag(Long deviceId, Long tagId) {
        LambdaQueryWrapper<DeviceTag> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DeviceTag::getDeviceId, deviceId);
        wrapper.eq(DeviceTag::getTagId, tagId);
        deviceTagMapper.delete(wrapper);
        return true;
    }
}