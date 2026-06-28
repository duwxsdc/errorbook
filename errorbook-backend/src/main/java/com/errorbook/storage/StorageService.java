package com.errorbook.storage;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;

/**
 * 文件存储服务抽象接口
 * <p>一期默认使用 LocalStorageImpl（本地磁盘），可通过 storage.type=minio 切换为 MinioStorageImpl。</p>
 * <p>统一封装上传 / 删除 / 访问URL / 读取流，业务层不感知底层存储介质。</p>
 * <p>二期新增：统一文件命名规则 yyyyMMddHHmmss_UUID.后缀；带裁剪区域参数的上传重载。</p>
 */
public interface StorageService {

    /**
     * 上传 Multipart 文件
     *
     * @param file 前端上传的 MultipartFile
     * @return 上传结果（含 fileKey 与可访问URL）
     */
    UploadResult uploadFile(MultipartFile file);

    /**
     * 上传字节数组（用于程序内生成文件，如预处理后的图片）
     *
     * @param bytes         文件字节
     * @param originalName  原始文件名（用于推断扩展名）
     * @param contentType   内容类型
     * @return 上传结果
     */
    UploadResult uploadFile(byte[] bytes, String originalName, String contentType);

    /**
     * 上传字节数组并按裁剪区域裁剪（二期新增）
     * <p>仅将裁剪区域内图像送入 OCR 识别，原始完整图片仍由存储层保留存档。
     * cropArea 为 null 时退化为普通上传。</p>
     *
     * @param bytes         原始文件字节
     * @param originalName  原始文件名（用于推断扩展名）
     * @param contentType   内容类型
     * @param cropArea      裁剪区域（null 表示不裁剪）
     * @return 上传结果（fileKey 指向裁剪后图像）
     */
    UploadResult uploadFile(byte[] bytes, String originalName, String contentType, CropArea cropArea);

    /**
     * 删除单个文件
     *
     * @param fileKey 文件标识
     */
    void deleteFile(String fileKey);

    /**
     * 批量删除文件
     *
     * @param fileKeys 文件标识列表
     */
    void batchDelete(List<String> fileKeys);

    /**
     * 获取可访问URL
     * <p>本地实现返回相对路径（如 /file/local/xxx.png，由 FileController 输出流）；
     * MinIO 实现返回预签名 GET URL（可直接访问）。</p>
     *
     * @param fileKey 文件标识
     * @return 可访问URL
     */
    String getAccessUrl(String fileKey);

    /**
     * 获取文件输入流
     *
     * @param fileKey 文件标识
     * @return 输出流（调用方负责关闭）
     */
    InputStream getFileStream(String fileKey);
}
