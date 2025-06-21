package com.llm.nlp.service;

import com.llm.nlp.entity.NlpKnowledgeConfig;

public interface NlpKnowledgeConfigService {
    
    /**
     * 获取知识配置（只有一条数据）
     * @return 知识配置对象，其中key字段已加密
     */
    NlpKnowledgeConfig getKnowledgeConfig();
} 