package com.llm.nlp.service.impl;

import com.llm.nlp.entity.NlpKnowledgeConfig;
import com.llm.nlp.mapper.NlpKnowledgeConfigMapper;
import com.llm.nlp.service.NlpKnowledgeConfigService;
import com.llm.nlp.util.AESUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class NlpKnowledgeConfigServiceImpl implements NlpKnowledgeConfigService {

    @Autowired
    private NlpKnowledgeConfigMapper nlpKnowledgeConfigMapper;

    @Override
    public NlpKnowledgeConfig getKnowledgeConfig() {
        NlpKnowledgeConfig config = nlpKnowledgeConfigMapper.selectKnowledgeConfig();
        
        if (config != null && config.getKey() != null) {
            try {
                // 加密key字段
                String decryptedKey = AESUtil.encrypt(config.getKey());
                config.setKey(decryptedKey);
            } catch (Exception e) {
                // 如果解密失败，可以记录日志，但不抛出异常，保证接口正常返回
                System.err.println("加密key字段失败: " + e.getMessage());
            }
        }
        
        return config;
    }
} 