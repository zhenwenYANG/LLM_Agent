package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CsAgentUserExperience {
    private Long id;
    private Long agentId;
    private String quickCommands;
    private Integer createdBy;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
