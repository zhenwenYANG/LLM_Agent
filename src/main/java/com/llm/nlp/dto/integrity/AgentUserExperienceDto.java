package com.llm.nlp.dto.integrity;

import lombok.Data;

@Data
public class AgentUserExperienceDto {
    private Long id;
    private Long agentId;
    /** 快捷指令配置(JSON格式) */
    private String quickCommands;
    private Integer createdBy;
    private String createTime;
    private String updateTime;
}
