package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.AgentDto;
import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import java.util.List;

public interface AgentService {
    String addAgent(AgentDto agentDto);
    
    String updateAgent(AgentDto agentDto);
    
    String deleteAgent(Long id);
    
    List<AgentDto> getAllAgents(String name);

    /**
     * 绑定智能体和分组的关系
     * @param type 绑定类型（1：智能体绑定多个分组，2：分组绑定多个智能体）
     * @param agentIds 智能体ID列表
     * @param groupIds 分组ID列表
     * @return 错误信息，如果为null则表示绑定成功
     */
    String bindAgentsAndGroups(Integer type, List<Long> agentIds, List<Long> groupIds);

    List<KnowledgeBaseDto> getKnowledgeBasesByAgent(Long agentId);

    /**
     * 单个知识库绑定/解绑智能体
     * @param agentId 智能体ID
     * @param knowledgeId 知识库ID
     * @param bind true=绑定  false=解绑
     * @return 错误信息，为 null 表示成功
     */
    String updateAgentKnowledge(Long agentId, Long knowledgeId, boolean bind);
}