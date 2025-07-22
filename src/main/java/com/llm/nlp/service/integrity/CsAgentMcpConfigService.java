package com.llm.nlp.service.integrity;

import java.util.List;

public interface CsAgentMcpConfigService {
    /**
     * 绑定智能体与MCP
     */
    void bind(Long agentId, Long mcpId);

    /**
     * 解绑智能体与MCP
     */
    void unbind(Long agentId, Long mcpId);

    /**
     * 获取智能体绑定的MCP服务ID列表
     */
    List<Long> getMcpIdsByAgentId(Long agentId);
} 