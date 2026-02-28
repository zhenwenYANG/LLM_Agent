package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.AgentDto;
import com.llm.nlp.entity.integrity.CsAgentVoiceDevice;
import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.dto.integrity.TemplateDto;
import java.util.List;

public interface AgentService {
    String addAgent(AgentDto agentDto);
    
    String updateAgent(AgentDto agentDto);
    
    String deleteAgent(Long id);
    
    List<AgentDto> getAllAgents(String name);

    /**
     * 智能体绑定多个分组
     * @param agentId 智能体ID
     * @param groupIds 分组ID列表
     * @return 错误信息，为null表示成功
     */
    String bindAgentToGroups(Long agentId, List<Long> groupIds);

    List<KnowledgeBaseDto> getKnowledgeBasesByAgent(Long agentId);

    /**
     * 单个知识库绑定/解绑智能体
     * @param agentId 智能体ID
     * @param knowledgeId 知识库ID
     * @param bind true=绑定  false=解绑
     * @return 错误信息，为 null 表示成功
     */
    String updateAgentKnowledge(Long agentId, Long knowledgeId, boolean bind);

    /**
     * 根据用户ID查询智能体列表
     * 逻辑：用户绑定分组 -> 分组绑定智能体
     * 注意：分组绑定不限时(status=0)，需要查出所有智能体列表
     * @param userId 用户ID
     * @return 智能体列表
     */
    List<AgentDto> getAgentsByUserId(Long userId);

    /**
     * 根据智能体ID查询绑定的模板列表
     * @param agentId 智能体ID
     * @return 模板列表
     */
    List<TemplateDto> getTemplatesByAgent(Long agentId);

    /**
     * 单个模板绑定/解绑智能体
     * @param agentId 智能体ID
     * @param templateId 模板ID
     * @param bind true=绑定  false=解绑
     * @param createdBy 操作人ID
     * @return 错误信息，为 null 表示成功
     */
    String updateAgentTemplate(Long agentId, Long templateId, boolean bind, Integer createdBy);

    /**
     * 智能体批量绑定模板
     * @param agentId 智能体ID
     * @param templateIds 模板ID列表，可以为null或空集合（表示解除所有绑定）
     * @param createdBy 操作人ID
     * @return 错误信息，为null表示成功
     */
    String bindAgentToTemplates(Long agentId, List<Long> templateIds, Integer createdBy);

    /**
     * 智能体绑定/解绑语音设备和音色（支持多设备）
     * @param agentId 智能体ID
     * @param deviceIds 设备ID列表，可为null或空
     * @param deviceNames 设备名称列表（与deviceIds按索引对应），可为null或空
     * @param voiceId 音色ID，可为null或空
     * @param voiceName 音色名称，可为null或空
     * @return 错误信息，为null表示成功
     */
    String bindAgentVoiceDevices(Long agentId, List<String> deviceIds, List<String> deviceNames, String voiceId, String voiceName);

    /**
     * 根据智能体ID查询绑定的语音设备和音色列表
     * @param agentId 智能体ID
     * @return 绑定列表，未绑定时为空列表
     */
    List<CsAgentVoiceDevice> getAgentVoiceDevices(Long agentId);
}