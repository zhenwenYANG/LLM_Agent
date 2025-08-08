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

    /**
     * Upload a file to a specific directory using the original filename.
     * If a file with the same name already exists in that directory, it will be overwritten.
     *
     * This keeps the previous UUID-based upload method intact for other callers.
     *
     * @param file 文件（使用其原始文件名）
     * @param dir  目录（以 "/" 分隔），可为空或多级
     * @return 上传后的公网访问地址
     */
    public String uploadFileWithOriginalName(MultipartFile file, String dir) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("file 不能为空");
        }
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("原始文件名不能为空");
        }

        // 仅取文件名，去掉可能包含的路径片段，防止目录穿越
        int slashPos = Math.max(originalFilename.lastIndexOf('/'), originalFilename.lastIndexOf('\\'));
        String safeFileName = slashPos >= 0 ? originalFilename.substring(slashPos + 1) : originalFilename;

        // 目录清洗
        String directory = (dir == null) ? "" : dir.trim();
        if (directory.startsWith("/")) {
            directory = directory.substring(1);
        }
        if (directory.endsWith("/")) {
            directory = directory.substring(0, directory.length() - 1);
        }

        String objectName = (directory.isBlank() ? "" : directory + "/") + safeFileName;

        // PutObject 会覆盖同名对象
        minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .contentType(file.getContentType())
                .stream(file.getInputStream(), file.getSize(), -1)
                .build());

        return getPublicObjectUrl(objectName);
    }

    /**
     * Replace existing object in MinIO with a new file while keeping the same object name
     *
     * @param fileUrl The full url of the object to be replaced (e.g. http://ip:9000/bucket/path/to/file.ext)
     * @param file    The new file content
     */
    public void replaceObjectByUrl(String fileUrl, org.springframework.web.multipart.MultipartFile file) throws Exception {
        if (fileUrl == null || fileUrl.isBlank()) {
            throw new IllegalArgumentException("fileUrl 不能为空");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("file 不能为空");
        }
        String prefix = endpoint + "/" + bucketName + "/";
        if (!fileUrl.startsWith(prefix)) {
            throw new IllegalArgumentException("非法的 MinIO 地址，必须以 " + prefix + " 开头");
        }
        String objectName = fileUrl.substring(prefix.length());
        // 覆盖上传（PutObject 会自动覆盖同名文件）
        minioClient.putObject(PutObjectArgs.builder()
                .bucket(bucketName)
                .object(objectName)
                .contentType(file.getContentType())
                .stream(file.getInputStream(), file.getSize(), -1)
                .build());
    }

    /**
     * Upload a file to MinIO with a custom directory path provided by the caller.
     * The directory parameter supports multi-level directories separated by '/'.
     *
     * @param file 文件
     * @param dir  自定义目录（"/" 分隔多级），可为空
     * @return 上传后文件的公网访问地址
     */
    public String uploadFile(MultipartFile file, String dir) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("file 不能为空");
        }
        // 目录清洗
        String directory = (dir == null) ? "" : dir.trim();
        if (directory.startsWith("/")) {
            directory = directory.substring(1);
        }
        if (directory.endsWith("/")) {
            directory = directory.substring(0, directory.length() - 1);
        }

        // 生成唯一文件名
        String uuid = UUID.randomUUID().toString();
        String fileExtension = getFileExtension(file.getOriginalFilename());
        String objectName = (directory.isBlank() ? "" : directory + "/") + uuid + fileExtension;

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
}