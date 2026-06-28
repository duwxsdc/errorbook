package com.errorbook.storage;

import com.errorbook.common.BizException;
import com.errorbook.context.RequestContext;
import com.errorbook.util.ImagePreprocessUtil;
import io.minio.BucketExistsArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.RemoveObjectsArgs;
import io.minio.StatObjectArgs;
import io.minio.GetObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.messages.DeleteObject;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * MinIO 对象存储实现（一期不实例化，代码完整可切换）
 * <p>当 storage.type=minio 时生效。需在 application.yml 配置 endpoint/accessKey/secretKey/bucketName。
 * 提供：上传 / 删除 / 批量删除 / 预签名GET URL / 读取流 完整实现。</p>
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "storage.type", havingValue = "minio")
public class MinioStorageImpl implements StorageService {

    @Value("${storage.minio.endpoint:}")
    private String endpoint;

    @Value("${storage.minio.access-key:}")
    private String accessKey;

    @Value("${storage.minio.secret-key:}")
    private String secretKey;

    @Value("${storage.minio.bucket-name:error-book}")
    private String bucketName;

    @Value("${storage.minio.access-prefix:/file/minio}")
    private String accessPrefix;

    private final ImagePreprocessUtil imagePreprocessUtil;

    public MinioStorageImpl(ImagePreprocessUtil imagePreprocessUtil) {
        this.imagePreprocessUtil = imagePreprocessUtil;
    }

    private MinioClient minioClient;

    /** 预签名URL有效期（分钟） */
    private static final long PRESIGN_EXPIRE_MINUTES = 30;

    /**
     * 初始化 MinioClient 并确保 bucket 存在
     */
    @PostConstruct
    public void init() {
        if (endpoint == null || endpoint.isBlank()) {
            log.warn("MinIO endpoint 未配置，MinioStorageImpl 将无法正常工作");
            return;
        }
        this.minioClient = MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
                log.info("[{}] MinIO 创建 bucket: {}", RequestContext.REQUEST_ID.orElse("startup"), bucketName);
            }
            log.info("[{}] MinIO 初始化完成: {}/{}", RequestContext.REQUEST_ID.orElse("startup"), endpoint, bucketName);
        } catch (Exception e) {
            log.error("[{}] MinIO 初始化失败: {}", RequestContext.REQUEST_ID.orElse("startup"), e.getMessage(), e);
        }
    }

    @Override
    public UploadResult uploadFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("上传文件为空");
        }
        try {
            return uploadFile(file.getBytes(), file.getOriginalFilename(), file.getContentType());
        } catch (Exception e) {
            throw new BizException("读取上传文件字节失败", e);
        }
    }

    @Override
    public UploadResult uploadFile(byte[] bytes, String originalName, String contentType) {
        return uploadFile(bytes, originalName, contentType, null);
    }

    @Override
    public UploadResult uploadFile(byte[] bytes, String originalName, String contentType, CropArea cropArea) {
        ensureClient();
        if (bytes == null || bytes.length == 0) {
            throw new BizException("上传文件内容为空");
        }
        // 裁剪区域处理（二期新增）
        byte[] data = cropArea == null ? bytes : imagePreprocessUtil.crop(bytes, cropArea);
        // 统一命名规则：yyyyMMddHHmmss_UUID.后缀
        String objectKey = imagePreprocessUtil.generateTimeBasedKey(originalName);
        String ct = (contentType == null || contentType.isBlank()) ? "application/octet-stream" : contentType;
        // 裁剪后输出为 PNG，修正 contentType
        if (cropArea != null) {
            ct = "image/png";
            if (!objectKey.endsWith(".png")) {
                objectKey = objectKey.replaceAll("\\.[^.]+$", "") + ".png";
            }
        }
        try (ByteArrayInputStream bais = new ByteArrayInputStream(data)) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectKey)
                    .stream(bais, data.length, -1)
                    .contentType(ct)
                    .build());
        } catch (Exception e) {
            throw new BizException("MinIO 上传失败: " + objectKey, e);
        }
        log.info("[{}] MinIO 上传成功: {} ({} 字节, 裁剪={})",
                RequestContext.REQUEST_ID.orElse("unknown"), objectKey, data.length, cropArea != null);
        return new UploadResult(objectKey, getAccessUrl(objectKey), originalName, ct);
    }

    @Override
    public void deleteFile(String fileKey) {
        ensureClient();
        if (fileKey == null || fileKey.isBlank()) {
            return;
        }
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(bucketName)
                    .object(fileKey)
                    .build());
            log.info("[{}] MinIO 删除文件: {}", RequestContext.REQUEST_ID.orElse("unknown"), fileKey);
        } catch (Exception e) {
            throw new BizException("MinIO 删除失败: " + fileKey, e);
        }
    }

    @Override
    public void batchDelete(List<String> fileKeys) {
        ensureClient();
        if (fileKeys == null || fileKeys.isEmpty()) {
            return;
        }
        try {
            List<DeleteObject> objects = fileKeys.stream()
                    .map(DeleteObject::new)
                    .collect(Collectors.toList());
            minioClient.removeObjects(RemoveObjectsArgs.builder()
                    .bucket(bucketName)
                    .objects(objects)
                    .build());
            log.info("[{}] MinIO 批量删除 {} 个文件", RequestContext.REQUEST_ID.orElse("unknown"), objects.size());
        } catch (Exception e) {
            throw new BizException("MinIO 批量删除失败", e);
        }
    }

    @Override
    public String getAccessUrl(String fileKey) {
        ensureClient();
        if (fileKey == null || fileKey.isBlank()) {
            return null;
        }
        try {
            // 预签名 GET URL，有效期 30 分钟
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(io.minio.http.Method.GET)
                    .bucket(bucketName)
                    .object(fileKey)
                    .expiry((int) PRESIGN_EXPIRE_MINUTES, TimeUnit.MINUTES)
                    .build());
        } catch (Exception e) {
            log.warn("[{}] MinIO 预签名URL生成失败 fileKey={}: {}", RequestContext.REQUEST_ID.orElse("unknown"), fileKey, e.getMessage());
            // 兜底返回拼接URL（可能不可访问）
            return accessPrefix + "/" + fileKey;
        }
    }

    @Override
    public InputStream getFileStream(String fileKey) {
        ensureClient();
        if (fileKey == null || fileKey.isBlank()) {
            throw new BizException("fileKey 为空");
        }
        try {
            return minioClient.getObject(GetObjectArgs.builder()
                    .bucket(bucketName)
                    .object(fileKey)
                    .build());
        } catch (ErrorResponseException e) {
            throw new BizException("MinIO 文件不存在: " + fileKey);
        } catch (Exception e) {
            throw new BizException("MinIO 读取文件失败: " + fileKey, e);
        }
    }

    private void ensureClient() {
        if (minioClient == null) {
            throw new BizException("MinIO 未初始化，请检查 storage.minio.endpoint 配置");
        }
    }

    private String extractExtension(String originalName) {
        if (originalName == null) {
            return "";
        }
        int idx = originalName.lastIndexOf('.');
        return idx < 0 ? "" : originalName.substring(idx).toLowerCase();
    }

    /**
     * 兼容编译期未使用导入（保留 Duration 引用以备扩展）
     */
    @SuppressWarnings("unused")
    private Duration presignDuration() {
        return Duration.ofMinutes(PRESIGN_EXPIRE_MINUTES);
    }

    /**
     * 兼容编译期 StatObjectArgs 引用，可用于对象存在性校验
     */
    @SuppressWarnings("unused")
    private boolean exists(String objectKey) {
        try {
            minioClient.statObject(StatObjectArgs.builder().bucket(bucketName).object(objectKey).build());
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
