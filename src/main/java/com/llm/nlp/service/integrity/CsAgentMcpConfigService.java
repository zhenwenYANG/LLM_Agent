package com.llm.nlp.service.integrity;

import java.util.List;

public interface CsAgentMcpConfigService {
    /**
     * 绑定智能体与MCP
     */
    void bind(Long agentId, String mcpId);

    /**
     * 解绑智能体与MCP
     */
    void unbind(Long agentId, String mcpId);

    /**
     * 获取智能体绑定的MCP服务ID列表
     */
    List<String> getMcpIdsByAgentId(Long agentId);
} 