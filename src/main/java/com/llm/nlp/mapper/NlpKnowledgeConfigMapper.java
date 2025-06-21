package com.llm.nlp.mapper;

import com.llm.nlp.entity.NlpKnowledgeConfig;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface NlpKnowledgeConfigMapper {
    
    /**
     * 获取知识配置（只有一条数据）
     * @return 知识配置对象
     */
    NlpKnowledgeConfig selectKnowledgeConfig();
} 