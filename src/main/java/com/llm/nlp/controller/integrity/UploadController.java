package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.service.integrity.MinioService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/integrity/images")
public class UploadController {

    @Resource
    private MinioService minioService;

    /**
     * 上传图片到指定目录
     *
     * @param file 图片文件
     * @return 包含图片URL的响应
     */
    @PostMapping("/upload")
    public ApiResult<String> uploadImage(
            @RequestParam("file") MultipartFile file) {
        try {
            // 检查文件是否为空
            if (file.isEmpty()) {
                return ApiResult.error("上传文件不能为空");
            }

            // 检查文件类型
            String contentType = file.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return ApiResult.error("请上传图片文件");
            }

            // 上传到MinIO
            String imageUrl = minioService.uploadImage(file);
            return ApiResult.success(imageUrl);
        } catch (Exception e) {
            return ApiResult.error(e.getMessage());
        }
    }
}