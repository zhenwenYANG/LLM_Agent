package com.llm.nlp.service.integrity;

public interface AgentChatService {
    /**
     * 根据智能体ID与用户消息，调用对应模型并返回回复。
     * @param agentId 智能体ID
     * @param message 用户消息
     * @return 模型回复
     */
    String chat(String agentId, String message);
}
