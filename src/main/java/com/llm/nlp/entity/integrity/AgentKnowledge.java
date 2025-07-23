package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AgentKnowledge {
    private Long id;
    private Long agentId;
    private Long knowledgeId;
    private LocalDateTime createTime;
} 