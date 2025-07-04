package com.llm.nlp.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ApiCategoryRelation {
    private Long id;
    private Long apiId; // API ID
    private Long categoryId; // 目录ID
    private LocalDateTime createTime;
} 