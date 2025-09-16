package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.AgentUserExperienceDto;

public interface CsAgentUserExperienceService {

    /**
     * 根据智能体ID获取用户体验配置
     * @param agentId 智能体ID
     * @return 用户体验配置DTO，如果不存在则返回null
     */
    AgentUserExperienceDto getByAgentId(Long agentId);

    /**
     * 保存或更新智能体用户体验配置
     * 逻辑：根据智能体ID，有则修改，无则新增，保证一个智能体只有一条配置
     * @param agentId 智能体ID
     * @param quickCommands 快捷指令(JSON格式)
     * @param createdBy 操作人ID
     * @return 错误信息，为null表示成功
     */
    String saveOrUpdate(Long agentId, String quickCommands, Integer createdBy);

    /**
     * 删除智能体用户体验配置
     * @param agentId 智能体ID
     * @return 错误信息，为null表示成功
     */
    String deleteByAgentId(Long agentId);
}
