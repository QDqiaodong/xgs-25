package com.example.device.controller;

import com.example.device.common.Result;
import com.example.device.entity.BusinessTag;
import com.example.device.service.BusinessTagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/business-tag")
public class BusinessTagController {

    @Autowired
    private BusinessTagService businessTagService;

    @GetMapping("/list")
    public Result<List<BusinessTag>> getBusinessTagList() {
        List<BusinessTag> tags = businessTagService.getAllEnabled();
        return Result.success(tags);
    }

    @GetMapping("/all")
    public Result<List<BusinessTag>> getAllBusinessTags() {
        List<BusinessTag> tags = businessTagService.list();
        return Result.success(tags);
    }

    @GetMapping("/{id}")
    public Result<BusinessTag> getBusinessTagById(@PathVariable Long id) {
        BusinessTag tag = businessTagService.getById(id);
        return Result.success(tag);
    }

    @GetMapping("/byDevice/{deviceId}")
    public Result<List<BusinessTag>> getTagsByDeviceId(@PathVariable Long deviceId) {
        List<BusinessTag> tags = businessTagService.getTagsByDeviceId(deviceId);
        return Result.success(tags);
    }

    @PostMapping
    public Result<BusinessTag> createBusinessTag(@RequestBody BusinessTag businessTag) {
        boolean saved = businessTagService.save(businessTag);
        if (saved) {
            return Result.success("创建成功", businessTag);
        }
        return Result.error("创建失败");
    }

    @PutMapping
    public Result<BusinessTag> updateBusinessTag(@RequestBody BusinessTag businessTag) {
        boolean updated = businessTagService.updateById(businessTag);
        if (updated) {
            return Result.success("更新成功", businessTag);
        }
        return Result.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<String> deleteBusinessTag(@PathVariable Long id) {
        boolean deleted = businessTagService.removeById(id);
        if (deleted) {
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }

    @PostMapping("/bind/{deviceId}")
    public Result<String> bindTags(@PathVariable Long deviceId, @RequestBody List<Long> tagIds) {
        boolean success = businessTagService.bindTags(deviceId, tagIds);
        if (success) {
            return Result.success("绑定成功");
        }
        return Result.error("绑定失败");
    }

    @DeleteMapping("/unbind/{deviceId}/{tagId}")
    public Result<String> unbindTag(@PathVariable Long deviceId, @PathVariable Long tagId) {
        boolean success = businessTagService.unbindTag(deviceId, tagId);
        if (success) {
            return Result.success("解绑成功");
        }
        return Result.error("解绑失败");
    }
}