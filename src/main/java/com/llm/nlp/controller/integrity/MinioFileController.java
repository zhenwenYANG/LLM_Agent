package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.service.integrity.MinioService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 通用文件上传接口，将文件上传到 MinIO 的指定目录。
 * 前端需提供两个字段：
 * 1. dir  目录路径，使用 '/' 分隔多级目录，示例："folder1/folder2"；可为空。
 * 2. file 文件本身。
 */
@RestController
@RequestMapping("/api/integrity/files")
public class MinioFileController {

    @Resource
    private MinioService minioService;

    /**
     * 上传文件到 MinIO 指定目录。
     *
     * @param dir  目录路径，"/" 分隔多级目录，空串或 null 表示根目录
     * @param file 要上传的文件
     * @return 文件的外部访问 URL
     */
    @PostMapping("/upload")
    public ApiResult<String> uploadFile(@RequestParam(value = "dir") String dir,
                                        @RequestParam("file") MultipartFile file) {
        try {
            if (file == null || file.isEmpty()) {
                return ApiResult.error("上传文件不能为空");
            }
            if (null == dir || dir.isEmpty()) {
                return ApiResult.error("文件地址不能为空");
            }
            // 使用原始文件名并在同名情况下覆盖
            String url = minioService.uploadFileWithOriginalName(file, dir);
            return ApiResult.success(url);
        } catch (Exception e) {
            return ApiResult.error(e.getMessage());
        }
    }

    /**
     * 替换 MinIO 上已存在的文件，保持原文件 URL 不变
     */
    @PostMapping("/replace")
    public ApiResult<Boolean> replaceKnowledgeFile(@RequestParam("url") String url,
                                                   @RequestParam("file") MultipartFile file) {
        try {
            if (url == null || url.isBlank()) {
                return ApiResult.error("url 不能为空");
            }
            if (file == null || file.isEmpty()) {
                return ApiResult.error("文件不能为空");
            }
            // 校验文件格式是否一致（根据扩展名）
            String oldExt = getFileExtension(url).toLowerCase();
            String newExt = getFileExtension(file.getOriginalFilename()).toLowerCase();
            if (!oldExt.equals(newExt)) {
                return ApiResult.error("文件格式不一致");
            }
            // 调用 MinIO 覆盖上传
            minioService.replaceObjectByUrl(url, file);
            return ApiResult.success(true, "替换成功");
        } catch (Exception e) {
            return ApiResult.error("替换失败：" + e.getMessage());
        }
    }

    private String getFileExtension(String path) {
        if (path == null || !path.contains(".")) {
            return "";
        }
        return path.substring(path.lastIndexOf('.') + 1);
    }

    /**
     * 删除 MinIO 上的文件
     */
    @DeleteMapping("/delete")
    public ApiResult<Boolean> deleteFile(@RequestParam("url") String url) {
        try {
            if (url == null || url.isBlank()) {
                return ApiResult.error("url 不能为空");
            }
            minioService.deleteObjectByUrl(url);
            return ApiResult.success(true, "删除成功");
        } catch (Exception e) {
            return ApiResult.error("删除失败：" + e.getMessage());
        }
    }
}