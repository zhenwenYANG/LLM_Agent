package com.llm.nlp.service.integrity;

import com.llm.nlp.util.DateUtils;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
public class MinioService {

    @Resource
    private MinioClient minioClient;

    @Value("${minio.bucket}")
    private String bucketName;

    @Value("${minio.endpoint}")
    private String endpoint;


    public String uploadImage(MultipartFile file) throws Exception {
        // 生成UUID文件名
        String uuid = UUID.randomUUID().toString();
        String fileExtension = getFileExtension(file.getOriginalFilename());
        String objectName = "integrity_icon" + "/" + DateUtils.today() + "/" + uuid + fileExtension;

        // 上传文件
        minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .contentType(file.getContentType())
                .stream(file.getInputStream(), file.getSize(), -1)
                .build());

        // 返回访问地址
        return getPublicObjectUrl(objectName);
    }

    public String uploadKnowledgeFile(MultipartFile file) throws Exception {
        // 生成 UUID 文件名
        String uuid = UUID.randomUUID().toString();
        String fileExtension = getFileExtension(file.getOriginalFilename());
        String objectName = "knowledge_file/source_file" + "/" + DateUtils.today() + "/" + uuid + fileExtension;

        // 上传文件
        minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .contentType(file.getContentType())
                .stream(file.getInputStream(), file.getSize(), -1)
                .build());

        // 返回访问地址
        return getPublicObjectUrl(objectName);
    }

    public String uploadBytes(byte[] data, String objectName, String contentType) throws Exception {
        java.io.ByteArrayInputStream bais = new java.io.ByteArrayInputStream(data);
        minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .contentType(contentType)
                .stream(bais, data.length, -1)
                .build());
        return getPublicObjectUrl(objectName);
    }

    public void deleteObjectByUrl(String fileUrl) throws Exception {
        if (fileUrl == null || fileUrl.isBlank()) {
            return;
        }
        String prefix = endpoint + "/" + bucketName + "/";
        if (!fileUrl.startsWith(prefix)) {
            return; // 非本桶文件忽略
        }
        String objectName = fileUrl.substring(prefix.length());
        minioClient.removeObject(io.minio.RemoveObjectArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .build());
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf("."));
    }

    private String getPublicObjectUrl(String objectName) {
        return endpoint + "/" + bucketName + "/" + objectName;
    }

}
