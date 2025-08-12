package com.llm.nlp.service.integrity;

import org.springframework.web.multipart.MultipartFile;

public interface KnowledgeFileService {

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

    /**
     * 手动上传知识库文件：原文件 + content_list 文件 + markdown 文件
     * 原文件存储到 knowledge_file/source_file；
     * 其余两个存储到 knowledge_file/miner_file/<uuid>/ 下，并以该 uuid 作为 miner_id；
     * 仅设置 file_name、file_size、file_path、miner_id、content_list_path、markdown_path，其余字段为 null。
     */
    com.llm.nlp.dto.integrity.KnowledgeFileDto uploadManualKnowledgeFile(
            Long knowledgeBaseId,
            MultipartFile sourceFile,
            MultipartFile contentListFile,
            MultipartFile markdownFile
    ) throws Exception;

    /**
     * 异步：提交文件上传解析任务，立即返回 job_id，同时先创建一条仅含源文件信息的记录（miner_id=job_id）。
     */
    java.util.Map<String, Object> uploadKnowledgeFileAsync(Long knowledgeBaseId,
                                                           MultipartFile file) throws Exception;

    /**
     * 异步：根据 jobId 轮询任务状态；
     * - 若 status=processing：返回 null（表示仍在处理）
     * - 若 status=finished：拉取结果、入库并返回对应的 KnowledgeFileDto
     */
    com.llm.nlp.dto.integrity.KnowledgeFileDto queryAsyncStatusAndUpsert(String jobId) throws Exception;
}
