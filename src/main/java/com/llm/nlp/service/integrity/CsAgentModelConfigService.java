package com.llm.nlp.service.integrity;

import com.llm.nlp.entity.integrity.CsAgentModelConfig;

public interface CsAgentModelConfigService {
    void saveOrUpdate(CsAgentModelConfig config);
    CsAgentModelConfig getByAgentId(Long agentId);
} 