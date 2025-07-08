package com.llm.nlp.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ApiCategory {
    private Long id;
    private String categoryName; // 目录名称
    private Long parentId; // 父目录ID，根目录为null
    private Integer sortOrder; // 排序顺序
    private String description; // 目录描述
    private String user; // 用户字段
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
} 