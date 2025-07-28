package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsAgentModelConfig;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CsAgentModelConfigMapper {
    CsAgentModelConfig selectByAgentId(Long agentId);
    int insert(CsAgentModelConfig config);
    int update(CsAgentModelConfig config);
    int countByModelId(Long modelId);
} 