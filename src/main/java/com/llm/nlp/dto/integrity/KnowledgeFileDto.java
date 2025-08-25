package com.llm.nlp.dto.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KnowledgeFileDto {
    private Long id;
    private String fileName;
    private String filePath;
    private Double fileSize; // KB
    private LocalDateTime createTime;
    private String minerId;
    private String pdfLayoutPath;
    private String contentBlockPath;
    private String enhanceLayoutPath;
    private String contentListPath;
    private String markdownPath;
    private String graphmlPath;

    /**
     * 解析状态：成功、失败、识别中
     */
    private Integer status;
} 