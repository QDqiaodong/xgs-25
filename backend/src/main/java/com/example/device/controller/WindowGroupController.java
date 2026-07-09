package com.example.device.controller;

import com.example.device.common.Result;
import com.example.device.entity.WindowGroup;
import com.example.device.service.WindowGroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/window-group")
public class WindowGroupController {

    @Autowired
    private WindowGroupService windowGroupService;

    @GetMapping("/list")
    public Result<List<WindowGroup>> getWindowGroupList() {
        List<WindowGroup> groups = windowGroupService.getAllEnabled();
        return Result.success(groups);
    }

    @GetMapping("/all")
    public Result<List<WindowGroup>> getAllWindowGroups() {
        List<WindowGroup> groups = windowGroupService.list();
        return Result.success(groups);
    }

    @GetMapping("/{id}")
    public Result<WindowGroup> getWindowGroupById(@PathVariable Long id) {
        WindowGroup group = windowGroupService.getById(id);
        return Result.success(group);
    }

    @PostMapping
    public Result<WindowGroup> createWindowGroup(@RequestBody WindowGroup windowGroup) {
        boolean saved = windowGroupService.save(windowGroup);
        if (saved) {
            return Result.success("创建成功", windowGroup);
        }
        return Result.error("创建失败");
    }

    @PutMapping
    public Result<WindowGroup> updateWindowGroup(@RequestBody WindowGroup windowGroup) {
        boolean updated = windowGroupService.updateById(windowGroup);
        if (updated) {
            return Result.success("更新成功", windowGroup);
        }
        return Result.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public Result<String> deleteWindowGroup(@PathVariable Long id) {
        boolean deleted = windowGroupService.removeById(id);
        if (deleted) {
            return Result.success("删除成功");
        }
        return Result.error("删除失败");
    }
}