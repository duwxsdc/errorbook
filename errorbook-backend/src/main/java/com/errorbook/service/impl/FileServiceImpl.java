package com.errorbook.service.impl;

import com.errorbook.service.FileService;
import com.errorbook.storage.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.InputStream;

/**
 * 文件访问服务实现
 * <p>转发到 StorageService 实现本地/MinIO 透明读取。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileServiceImpl implements FileService {

    private final StorageService storageService;

    @Override
    public InputStream getFileStream(String fileKey) {
        return storageService.getFileStream(fileKey);
    }

    @Override
    public String guessContentType(String fileKey) {
        if (fileKey == null) {
            return "application/octet-stream";
        }
        String lower = fileKey.toLowerCase();
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        if (lower.endsWith(".bmp")) {
            return "image/bmp";
        }
        if (lower.endsWith(".pdf")) {
            return "application/pdf";
        }
        if (lower.endsWith(".txt")) {
            return "text/plain; charset=utf-8";
        }
        return "application/octet-stream";
    }
}
