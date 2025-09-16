package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AgentTemplate {
    private Long id;
    private Long agentId;
    private Long templateId;
    private LocalDateTime createTime;
    private Integer createdBy;
}
