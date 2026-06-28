package com.errorbook.service;

import com.errorbook.dto.StuUserConfig;
import com.errorbook.vo.MySpaceVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 我的空间服务接口
 * <p>提供学生信息 + 错题统计 + 个性化配置（名言、AI思考开关）的查询与更新。</p>
 */
public interface MySpaceService {

    /**
     * 获取我的空间页面数据（学生信息 + 统计 + 配置）
     */
    MySpaceVO getMySpace();

    /**
     * 更新学生基本信息（姓名、年级）
     */
    void updateProfile(String name, String grade);

    /**
     * 更新个性化配置（名言、AI思考开关等）
     */
    void updateConfig(StuUserConfig config);

    /**
     * 获取当前展示名言文本
     * <p>根据配置模式：随机模式从默认名言库随机取一条；自定义模式从 customMottos 取。</p>
     */
    String getCurrentMotto();

    /**
     * 上传头像图片
     * @param file 头像文件
     * @return 头像访问URL
     */
    String uploadAvatar(MultipartFile file);
}
