package com.errorbook.controller;

import com.errorbook.common.Result;
import com.errorbook.storage.StorageService;
import com.errorbook.storage.UploadResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 存储管理控制器（管理端）
 * <p>对外暴露 /api/v1/storage 下的文件删除、批量删除、获取访问URL 等管理操作。</p>
 * <p>上传入口统一由 UploadController 暴露在 POST /api/v1/storage/upload，此处仅管理操作。</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/storage")
@RequiredArgsConstructor
public class StorageController {

    private final StorageService storageService;

    /**
     * 获取文件可访问URL
     */
    @GetMapping("/url/{fileKey:.+}")
    public Result<Map<String, String>> getAccessUrl(@PathVariable String fileKey) {
        String url = storageService.getAccessUrl(fileKey);
        return Result.ok(Map.of("fileKey", fileKey, "accessUrl", url));
    }

    /**
     * 删除单个文件
     */
    @DeleteMapping("/{fileKey:.+}")
    public Result<Void> delete(@PathVariable String fileKey) {
        storageService.deleteFile(fileKey);
        return Result.ok(null, "删除成功");
    }

    /**
     * 批量删除文件
     */
    @DeleteMapping("/batch")
    public Result<Void> batchDelete(@RequestBody Map<String, List<String>> body) {
        List<String> fileKeys = body.get("fileKeys");
        if (fileKeys == null || fileKeys.isEmpty()) {
            return Result.fail("fileKeys 不能为空");
        }
        storageService.batchDelete(fileKeys);
        return Result.ok(null, "批量删除成功");
    }
}
