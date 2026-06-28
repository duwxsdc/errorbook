package com.errorbook.service;

import java.io.InputStream;

/**
 * 文件访问服务接口
 * <p>供 FileController 统一对外暴露文件流（本地存储 / MinIO 透明切换）。</p>
 */
public interface FileService {

    /**
     * 获取文件输入流
     *
     * @param fileKey 文件标识
     * @return 输入流（调用方负责关闭）
     */
    InputStream getFileStream(String fileKey);

    /**
     * 根据文件名后缀推断 Content-Type
     *
     * @param fileKey 文件标识
     * @return Content-Type
     */
    String guessContentType(String fileKey);
}
