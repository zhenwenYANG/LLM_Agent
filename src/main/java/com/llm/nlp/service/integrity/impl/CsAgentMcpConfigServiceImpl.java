package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.mapper.integrity.CsAgentMcpConfigMapper;
import com.llm.nlp.service.integrity.CsAgentMcpConfigService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CsAgentMcpConfigServiceImpl implements CsAgentMcpConfigService {

    @Resource
    private CsAgentMcpConfigMapper mapper;

    @Override
    @Transactional
    public void bind(Long agentId, String mcpId) {
        if (mapper.countByAgentAndMcp(agentId, mcpId) == 0) {
            com.llm.nlp.entity.integrity.CsAgentMcpConfig cfg = new com.llm.nlp.entity.integrity.CsAgentMcpConfig();
            cfg.setAgentId(agentId);
            cfg.setMcpId(mcpId);
            mapper.insert(cfg);
        }
    }

    @Override
    @Transactional
    public void unbind(Long agentId, String mcpId) {
        mapper.deleteByAgentAndMcp(agentId, mcpId);
    }

    @Override
    public List<String> getMcpIdsByAgentId(Long agentId) {
        return mapper.selectMcpIdsByAgentId(agentId);
    }
} 