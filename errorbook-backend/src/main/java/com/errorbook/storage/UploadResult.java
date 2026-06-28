package com.errorbook.storage;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 文件上传结果
 * <p>fileKey 为存储内部标识，accessUrl 为前端可访问URL。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UploadResult {

    /** 存储文件标识（本地为相对路径文件名，MinIO 为 objectKey） */
    private String fileKey;

    /** 可访问URL */
    private String accessUrl;

    /** 原始文件名 */
    private String originalName;

    /** 内容类型 */
    private String contentType;
}
