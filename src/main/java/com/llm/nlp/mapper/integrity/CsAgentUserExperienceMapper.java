package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsAgentUserExperience;
import com.llm.nlp.dto.integrity.AgentUserExperienceDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CsAgentUserExperienceMapper {

    /**
     * 根据智能体ID查询用户体验配置
     */
    CsAgentUserExperience selectByAgentId(@Param("agentId") Long agentId);

    /**
     * 根据智能体ID查询用户体验配置（返回DTO）
     */
    AgentUserExperienceDto selectDtoByAgentId(@Param("agentId") Long agentId);

    /**
     * 插入新配置
     */
    int insert(CsAgentUserExperience userExperience);

    /**
     * 根据智能体ID更新配置
     */
    int updateByAgentId(@Param("agentId") Long agentId, 
                       @Param("quickCommands") String quickCommands, 
                       @Param("createdBy") Integer createdBy);

    /**
     * 根据智能体ID删除配置
     */
    int deleteByAgentId(@Param("agentId") Long agentId);

    /**
     * 检查智能体是否已有配置
     */
    Integer countByAgentId(@Param("agentId") Long agentId);
}
