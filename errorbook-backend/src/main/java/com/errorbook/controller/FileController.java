package com.errorbook.controller;

import com.errorbook.service.FileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/**
 * 文件统一访问控制器
 * <p>对外暴露 GET /file/local/{fileKey} 与 GET /file/minio/{fileKey}，
 * 通过 FileService 转发到本地或 MinIO 存储，输出原始文件流。</p>
 * <p>注意：{fileKey:.+} 正则确保含点号的文件名能完整匹配，避免 Spring 截断扩展名。</p>
 */
@Slf4j
@RestController
@RequestMapping("/file")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    /**
     * 读取本地存储文件流
     */
    @GetMapping("/local/{fileKey:.+}")
    public ResponseEntity<InputStreamResource> getLocal(@PathVariable String fileKey) {
        return serveFile(fileKey);
    }

    /**
     * 读取 MinIO 存储文件流
     */
    @GetMapping("/minio/{fileKey:.+}")
    public ResponseEntity<InputStreamResource> getMinio(@PathVariable String fileKey) {
        return serveFile(fileKey);
    }

    /**
     * 统一输出文件流：Content-Type 由后缀推断，缓存 7 天，inline 展示
     */
    private ResponseEntity<InputStreamResource> serveFile(String fileKey) {
        InputStream is = fileService.getFileStream(fileKey);
        String contentType = fileService.guessContentType(fileKey);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(contentType));
        headers.setCacheControl(CacheControl.maxAge(7, TimeUnit.DAYS).cachePublic());
        // inline 展示，不强制下载（前端可右键另存）
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline");
        return ResponseEntity.ok()
                .headers(headers)
                .body(new InputStreamResource(is));
    }
}
