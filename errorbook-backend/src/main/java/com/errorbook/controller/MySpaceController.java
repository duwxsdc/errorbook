package com.errorbook.controller;

import com.errorbook.common.Result;
import com.errorbook.dto.StuUserConfig;
import com.errorbook.service.MySpaceService;
import com.errorbook.vo.MySpaceVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 我的空间控制器（二期新增）
 * <p>对外暴露 /api/v1/myspace 下的个人信息、统计、名言配置、AI思考开关接口。</p>
 * <p>对应前端 MySpace.vue 页面与全局名言展示组件。</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/myspace")
@RequiredArgsConstructor
public class MySpaceController {

    private final MySpaceService mySpaceService;

    /**
     * 获取我的空间页面数据（学生信息 + 统计 + 配置）
     */
    @GetMapping
    public Result<MySpaceVO> getMySpace() {
        return Result.ok(mySpaceService.getMySpace());
    }

    /**
     * 更新学生基本信息（姓名、年级）
     */
    @PutMapping("/profile")
    public Result<Void> updateProfile(@RequestParam(required = false) String name,
                                      @RequestParam(required = false) String grade) {
        mySpaceService.updateProfile(name, grade);
        return Result.ok(null, "个人信息已更新");
    }

    /**
     * 更新个性化配置（名言、AI思考开关等）
     */
    @PutMapping("/config")
    public Result<Void> updateConfig(@RequestBody StuUserConfig config) {
        mySpaceService.updateConfig(config);
        return Result.ok(null, "配置已更新");
    }

    /**
     * 获取当前展示名言文本（全局所有页面复用）
     * <p>根据用户配置：随机模式从默认名言库随机取；自定义模式从 customMottos 取；
     * 总开关关闭返回空串。</p>
     */
    @GetMapping("/motto")
    public Result<String> getCurrentMotto() {
        return Result.ok(mySpaceService.getCurrentMotto());
    }

    /**
     * 上传头像图片
     */
    @PutMapping("/avatar")
    public Result<Map<String, String>> uploadAvatar(@RequestParam("file") MultipartFile file) {
        String avatarUrl = mySpaceService.uploadAvatar(file);
        return Result.ok(Map.of("avatarUrl", avatarUrl));
    }
}
