package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsAgentMcpConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CsAgentMcpConfigMapper {
    int insert(CsAgentMcpConfig config);

    int deleteByAgentAndMcp(@Param("agentId") Long agentId, @Param("mcpId") String mcpId);

    List<String> selectMcpIdsByAgentId(@Param("agentId") Long agentId);

    int countByAgentAndMcp(@Param("agentId") Long agentId, @Param("mcpId") String mcpId);
} 