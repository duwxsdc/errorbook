package com.errorbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.errorbook.common.BizException;
import com.errorbook.constant.ErrorStatusConstant;
import com.errorbook.context.RequestContext;
import com.errorbook.dto.StuUserConfig;
import com.errorbook.entity.ErrorQuestion;
import com.errorbook.entity.ReviewTask;
import com.errorbook.entity.StuUser;
import com.errorbook.mapper.ErrorQuestionMapper;
import com.errorbook.mapper.ReviewTaskMapper;
import com.errorbook.mapper.StuUserMapper;
import com.errorbook.service.MySpaceService;
import com.errorbook.storage.StorageService;
import com.errorbook.storage.UploadResult;
import com.errorbook.util.JsonUtil;
import com.errorbook.vo.MySpaceVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 我的空间服务实现（二期新增）
 * <p>学生信息 + 错题统计 + 个性化配置（名言、AI思考开关）的查询与更新。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MySpaceServiceImpl implements MySpaceService {

    private final StuUserMapper stuUserMapper;
    private final ErrorQuestionMapper questionMapper;
    private final ReviewTaskMapper reviewTaskMapper;
    private final StorageService storageService;

    /** 默认名言库（随机模式从此抽取，可被 yml 配置覆盖） */
    @Value("${motto.default-list:书山有路勤为径，学海无涯苦作舟。|学然后知不足，教然后知困。|温故而知新，可以为师矣。|宝剑锋从磨砺出，梅花香自苦寒来。|业精于勤，荒于嬉。|少壮不努力，老大徒伤悲。}")
    private String defaultMottoList;

    /** 名言总开关默认值 */
    @Value("${motto.default-show:true}")
    private boolean defaultShowMotto;

    /** AI思考过程默认开关 */
    @Value("${ai.thought-process.default-enabled:false}")
    private boolean defaultShowAiThought;

    @Override
    public MySpaceVO getMySpace() {
        Long userId = RequestContext.USER_ID.orElse(1L);
        StuUser user = stuUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在: " + userId);
        }

        MySpaceVO vo = new MySpaceVO();
        vo.setId(user.getId());
        vo.setName(user.getName());
        vo.setGrade(user.getGrade());
        vo.setAvatarUrl(user.getAvatarUrl());

        // 统计：总错题、待复习、已掌握
        Long total = questionMapper.selectCount(
                new LambdaQueryWrapper<ErrorQuestion>().eq(ErrorQuestion::getUserId, userId)
        );
        vo.setTotalQuestions(total == null ? 0 : total.intValue());

        Long pending = reviewTaskMapper.selectCount(
                new LambdaQueryWrapper<ReviewTask>()
                        .eq(ReviewTask::getUserId, userId)
                        .eq(ReviewTask::getStatus, "PENDING")
                        .le(ReviewTask::getReviewDate, LocalDate.now())
        );
        vo.setPendingReview(pending == null ? 0 : pending.intValue());

        Long mastered = questionMapper.selectCount(
                new LambdaQueryWrapper<ErrorQuestion>()
                        .eq(ErrorQuestion::getUserId, userId)
                        .eq(ErrorQuestion::getStatusCode, ErrorStatusConstant.MASTERED)
        );
        vo.setMasteredCount(mastered == null ? 0 : mastered.intValue());

        // 个性化配置
        vo.setUserConfig(loadUserConfig(user));

        log.info("[{}] MySpaceService.getMySpace userId={} total={} pending={} mastered={}",
                RequestContext.REQUEST_ID.orElse("unknown"), userId,
                vo.getTotalQuestions(), vo.getPendingReview(), vo.getMasteredCount());
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProfile(String name, String grade) {
        Long userId = RequestContext.USER_ID.orElse(1L);
        StuUser user = stuUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在: " + userId);
        }
        if (name != null && !name.isBlank()) {
            user.setName(name.trim());
        }
        if (grade != null && !grade.isBlank()) {
            user.setGrade(grade.trim());
        }
        stuUserMapper.updateById(user);
        log.info("[{}] MySpaceService.updateProfile userId={} name={} grade={}",
                RequestContext.REQUEST_ID.orElse("unknown"), userId, user.getName(), user.getGrade());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateConfig(StuUserConfig config) {
        Long userId = RequestContext.USER_ID.orElse(1L);
        StuUser user = stuUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在: " + userId);
        }
        // 校验并规范化配置
        StuUserConfig normalized = normalizeConfig(config);
        user.setUserConfig(JsonUtil.toJson(normalized));
        stuUserMapper.updateById(user);
        log.info("[{}] MySpaceService.updateConfig userId={} config={}",
                RequestContext.REQUEST_ID.orElse("unknown"), userId, user.getUserConfig());
    }

    @Override
    public String getCurrentMotto() {
        Long userId = RequestContext.USER_ID.orElse(1L);
        StuUser user = stuUserMapper.selectById(userId);
        StuUserConfig config = loadUserConfig(user);

        // 名言总开关关闭时返回空串
        if (!Boolean.TRUE.equals(config.getShowMotto())) {
            return "";
        }

        // 自定义模式：从 customMottos 取（循环或随机）
        if ("自定义".equals(config.getMottoMode()) && config.getCustomMottos() != null && !config.getCustomMottos().isEmpty()) {
            List<String> customs = config.getCustomMottos();
            return customs.get(ThreadLocalRandom.current().nextInt(customs.size()));
        }

        // 随机模式：从默认名言库随机取一条
        List<String> defaults = Arrays.asList(defaultMottoList.split("\\|"));
        if (defaults.isEmpty()) {
            return "书山有路勤为径，学海无涯苦作舟。";
        }
        return defaults.get(ThreadLocalRandom.current().nextInt(defaults.size()));
    }

    /**
     * 加载用户配置，user_config 为空时返回默认配置
     */
    private StuUserConfig loadUserConfig(StuUser user) {
        if (user == null || user.getUserConfig() == null || user.getUserConfig().isBlank()) {
            StuUserConfig def = new StuUserConfig();
            def.setShowMotto(defaultShowMotto);
            def.setShowAiThought(defaultShowAiThought);
            return def;
        }
        StuUserConfig config = JsonUtil.parse(user.getUserConfig(), StuUserConfig.class);
        return config == null ? new StuUserConfig() : config;
    }

    /**
     * 校验并规范化配置，customMottos 最多3条
     */
    private StuUserConfig normalizeConfig(StuUserConfig config) {
        if (config == null) {
            return new StuUserConfig();
        }
        // customMottos 最多3条
        if (config.getCustomMottos() != null && config.getCustomMottos().size() > 3) {
            config.setCustomMottos(config.getCustomMottos().subList(0, 3));
        }
        // mottoMode 校验
        if (!"随机".equals(config.getMottoMode()) && !"自定义".equals(config.getMottoMode())) {
            config.setMottoMode("随机");
        }
        // mottoFontSize 校验
        if (!"小字".equals(config.getMottoFontSize()) && !"适中".equals(config.getMottoFontSize())) {
            config.setMottoFontSize("适中");
        }
        // mottoTextAlign 校验
        if (!"居左".equals(config.getMottoTextAlign()) && !"居中".equals(config.getMottoTextAlign())) {
            config.setMottoTextAlign("居中");
        }
        // dadTipFontSize 校验
        if (!"小".equals(config.getDadTipFontSize()) && !"中".equals(config.getDadTipFontSize()) && !"大".equals(config.getDadTipFontSize())) {
            config.setDadTipFontSize("中");
        }
        // 布尔字段默认值保护
        if (config.getShowMotto() == null) {
            config.setShowMotto(defaultShowMotto);
        }
        if (config.getShowAiThought() == null) {
            config.setShowAiThought(defaultShowAiThought);
        }
        return config;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String uploadAvatar(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("头像文件不能为空");
        }
        Long userId = RequestContext.USER_ID.orElse(1L);
        
        // 上传到存储服务
        UploadResult result = storageService.uploadFile(file);
        String avatarUrl = result.getAccessUrl();
        
        // 更新用户头像URL
        StuUser user = stuUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        user.setAvatarUrl(avatarUrl);
        stuUserMapper.updateById(user);
        
        log.info("[{}] MySpaceService.uploadAvatar userId={} avatarUrl={}",
                RequestContext.REQUEST_ID.orElse("unknown"), userId, avatarUrl);
        return avatarUrl;
    }
}
