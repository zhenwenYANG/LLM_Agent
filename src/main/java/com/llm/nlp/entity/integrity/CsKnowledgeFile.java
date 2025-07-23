package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CsKnowledgeFile {
    private Long id;
    /** 知识库ID */
    private Long knowledgeBaseId;
    /** 文件原名 */
    private String fileName;
    /** MinIO 对象路径（包含目录层级） */
    private String filePath;
    /** 文件大小 (KB) */
    private Double fileSize;
    /** 上传时间 */
    private LocalDateTime createTime;
} 