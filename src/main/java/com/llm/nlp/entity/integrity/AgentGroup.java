package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AgentGroup {
    private Long id;
    private Long agentId;
    private Long groupId;
    private LocalDateTime createTime;
} 