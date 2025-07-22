package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CsAgentMcpConfig {
    private Long id;
    private Long agentId;
    private Long mcpId;
    private LocalDateTime createTime;
} 