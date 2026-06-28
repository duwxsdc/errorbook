package com.errorbook.storage;

import com.errorbook.common.BizException;
import com.errorbook.context.RequestContext;
import com.errorbook.util.ImagePreprocessUtil;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

/**
 * 本地磁盘存储实现（一期默认）
 * <p>当 storage.type=local（或未配置）时生效，文件保存到 storage.local.upload-base-path 目录，
 * 文件名以 UUID 重命名，访问URL 形如 /file/local/{uuid}.{ext}，由 FileController 输出流。</p>
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "storage.type", havingValue = "local", matchIfMissing = true)
public class LocalStorageImpl implements StorageService {

    @Value("${storage.local.upload-base-path:./upload}")
    private String uploadBasePath;

    @Value("${storage.local.access-prefix:/file/local}")
    private String accessPrefix;

    private final ImagePreprocessUtil imagePreprocessUtil;

    public LocalStorageImpl(ImagePreprocessUtil imagePreprocessUtil) {
        this.imagePreprocessUtil = imagePreprocessUtil;
    }

    private Path uploadDir;

    /**
     * 启动时自动创建上传目录
     */
    @PostConstruct
    public void init() {
        this.uploadDir = Paths.get(uploadBasePath).toAbsolutePath().normalize();
        try {
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }
            log.info("[{}] LocalStorage 初始化完成，上传目录: {}", RequestContext.REQUEST_ID.orElse("startup"), uploadDir);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建本地上传目录: " + uploadDir, e);
        }
    }

    @Override
    public UploadResult uploadFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("上传文件为空");
        }
        try {
            return uploadFile(file.getBytes(), file.getOriginalFilename(), file.getContentType());
        } catch (IOException e) {
            throw new BizException("读取上传文件字节失败", e);
        }
    }

    @Override
    public UploadResult uploadFile(byte[] bytes, String originalName, String contentType) {
        return uploadFile(bytes, originalName, contentType, null);
    }

    @Override
    public UploadResult uploadFile(byte[] bytes, String originalName, String contentType, CropArea cropArea) {
        if (bytes == null || bytes.length == 0) {
            throw new BizException("上传文件内容为空");
        }
        // 裁剪区域处理（二期新增）：仅裁剪后图像入库，原始图片由调用方决定是否另行存档
        byte[] data = cropArea == null ? bytes : imagePreprocessUtil.crop(bytes, cropArea);
        // 统一命名规则：yyyyMMddHHmmss_UUID.后缀
        String fileKey = imagePreprocessUtil.generateTimeBasedKey(originalName);
        String ct = (contentType == null || contentType.isBlank()) ? "application/octet-stream" : contentType;
        // 裁剪后输出为 PNG，修正 contentType
        if (cropArea != null) {
            ct = "image/png";
            if (!fileKey.endsWith(".png")) {
                fileKey = fileKey.replaceAll("\\.[^.]+$", "") + ".png";
            }
        }
        Path target = uploadDir.resolve(fileKey);
        try {
            Files.copy(new java.io.ByteArrayInputStream(data), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new BizException("本地存储文件失败: " + fileKey, e);
        }
        log.info("[{}] 本地上传成功: {} ({} 字节, 裁剪={})",
                RequestContext.REQUEST_ID.orElse("unknown"), fileKey, data.length, cropArea != null);
        return new UploadResult(fileKey, getAccessUrl(fileKey), originalName, ct);
    }

    @Override
    public void deleteFile(String fileKey) {
        if (fileKey == null || fileKey.isBlank()) {
            return;
        }
        Path target = uploadDir.resolve(safeKey(fileKey));
        try {
            boolean deleted = Files.deleteIfExists(target);
            log.info("[{}] 本地删除文件 {}: {}", RequestContext.REQUEST_ID.orElse("unknown"), fileKey, deleted ? "成功" : "不存在");
        } catch (IOException e) {
            throw new BizException("删除本地文件失败: " + fileKey, e);
        }
    }

    @Override
    public void batchDelete(List<String> fileKeys) {
        if (fileKeys == null) {
            return;
        }
        for (String key : fileKeys) {
            try {
                deleteFile(key);
            } catch (Exception e) {
                log.warn("[{}] 批量删除失败 fileKey={}: {}", RequestContext.REQUEST_ID.orElse("unknown"), key, e.getMessage());
            }
        }
    }

    @Override
    public String getAccessUrl(String fileKey) {
        // 拼接访问前缀，去掉重复斜杠
        return accessPrefix + "/" + safeKey(fileKey);
    }

    @Override
    public InputStream getFileStream(String fileKey) {
        Path target = uploadDir.resolve(safeKey(fileKey));
        File f = target.toFile();
        if (!f.exists() || !f.isFile()) {
            throw new BizException("文件不存在: " + fileKey);
        }
        try {
            return new FileInputStream(f);
        } catch (IOException e) {
            throw new BizException("读取本地文件失败: " + fileKey, e);
        }
    }

    /**
     * 从原始文件名提取扩展名（含点，如 .png），无扩展名返回空串
     */
    private String extractExtension(String originalName) {
        if (originalName == null) {
            return "";
        }
        int idx = originalName.lastIndexOf('.');
        if (idx < 0) {
            return "";
        }
        return originalName.substring(idx).toLowerCase();
    }

    /**
     * 防止路径穿越：仅保留文件名部分
     */
    private String safeKey(String fileKey) {
        if (fileKey == null) {
            return "";
        }
        // 去掉可能携带的访问前缀（如 /file/local/）与目录分隔
        String name = fileKey;
        if (name.startsWith(accessPrefix)) {
            name = name.substring(accessPrefix.length());
        }
        name = name.replace("\\", "/").replaceAll("^/+", "");
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        return name;
    }
}
