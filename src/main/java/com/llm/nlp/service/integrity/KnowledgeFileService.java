package com.llm.nlp.service.integrity;

import org.springframework.web.multipart.MultipartFile;

public interface KnowledgeFileService {

    /**
     * 上传知识库文件
     * @param knowledgeBaseId 知识库ID
     * @param file 待上传文件
     * @return 文件 DTO
     * @throws Exception 异常
     */
    com.llm.nlp.dto.integrity.KnowledgeFileDto uploadKnowledgeFile(Long knowledgeBaseId, MultipartFile file) throws Exception;

    java.util.List<com.llm.nlp.dto.integrity.KnowledgeFileDto> getFiles(Long knowledgeBaseId);

    /**
     * 删除知识库文件（数据库记录 + MinIO 对象）
     */
    boolean deleteKnowledgeFile(Long id) throws Exception;

    /**
     * 更新指定知识库文件的 graphmlPath
     * @param id 文件主键
     * @param graphmlPath GraphML 路径
     * @return 错误信息，为 null 表示成功
     */
    String updateGraphmlPath(Long id, String graphmlPath);
}
