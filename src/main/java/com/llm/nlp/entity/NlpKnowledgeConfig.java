package com.llm.nlp.entity;

import lombok.Data;

@Data
public class NlpKnowledgeConfig {
    private Integer id;
    private Object knowledge;  // JSON字段，使用Object类型
    private Object technology; // JSON字段，使用Object类型
    private String key;        // 需要加密的字段
} 