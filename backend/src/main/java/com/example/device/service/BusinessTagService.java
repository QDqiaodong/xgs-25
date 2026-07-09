package com.example.device.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.device.entity.BusinessTag;

import java.util.List;

public interface BusinessTagService extends IService<BusinessTag> {

    List<BusinessTag> getAllEnabled();

    List<BusinessTag> getTagsByDeviceId(Long deviceId);

    boolean bindTags(Long deviceId, List<Long> tagIds);

    boolean unbindTag(Long deviceId, Long tagId);
}