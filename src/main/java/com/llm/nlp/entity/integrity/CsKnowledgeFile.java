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
    /** minerID */
    private String minerId;
    /** PDF 布局路径 */
    private String pdfLayoutPath;
    /** 内容块路径 */
    private String contentBlockPath;
    /** 增强布局路径 */
    private String enhanceLayoutPath;
    /** 内容列表路径 */
    private String contentListPath;
    /** Markdown 路径 */
    private String markdownPath;
    /** GraphML 路径（预留） */
    private String graphmlPath;
    /** Neo4j 上传状态：0待入库 1成功 2失败 */
    private Integer neo4jStatus;
} 