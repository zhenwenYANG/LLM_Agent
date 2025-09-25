package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CsConfig {
    private Long id;
    private String config;
    private String intelligentRouting; // 智能路由JSON配置
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
} 