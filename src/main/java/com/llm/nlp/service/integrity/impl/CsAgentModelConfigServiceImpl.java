package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.entity.integrity.CsAgentModelConfig;
import com.llm.nlp.mapper.integrity.CsAgentModelConfigMapper;
import com.llm.nlp.service.integrity.CsAgentModelConfigService;
import org.springframework.stereotype.Service;

@Service
public class CsAgentModelConfigServiceImpl implements CsAgentModelConfigService {
    private final CsAgentModelConfigMapper configMapper;

    public CsAgentModelConfigServiceImpl(CsAgentModelConfigMapper configMapper) {
        this.configMapper = configMapper;
    }

    @Override
    public void saveOrUpdate(CsAgentModelConfig config) {
        CsAgentModelConfig existingConfig = configMapper.selectByAgentId(config.getAgentId());
        if (existingConfig == null) {
            configMapper.insert(config);
        } else {
            configMapper.update(config);
        }
    }

    @Override
    public CsAgentModelConfig getByAgentId(Long agentId) {
        return configMapper.selectByAgentId(agentId);
    }
} 