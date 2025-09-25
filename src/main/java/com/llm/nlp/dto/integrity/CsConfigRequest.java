package com.llm.nlp.dto.integrity;

import lombok.Data;

@Data
public class CsConfigRequest {
    private String config;
    private String intelligentRouting; // 智能路由JSON配置
}
