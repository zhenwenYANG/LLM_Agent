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
} 