package com.llm.nlp.service.integrity;

import org.springframework.web.multipart.MultipartFile;

public interface KnowledgeFileService {

    /**
     * 上传知识库文件
     * @param knowledgeBaseId 知识库ID
     * @param file 待上传文件
     * @return 文件在 MinIO 上的访问路径
     * @throws Exception 异常
     */
    com.llm.nlp.dto.integrity.KnowledgeFileDto uploadKnowledgeFile(Long knowledgeBaseId, MultipartFile file) throws Exception;

    java.util.List<com.llm.nlp.dto.integrity.KnowledgeFileDto> getFiles(Long knowledgeBaseId);

    /**
     * 删除知识库文件（数据库记录 + MinIO 对象）
     */
    boolean deleteKnowledgeFile(Long id) throws Exception;
} 