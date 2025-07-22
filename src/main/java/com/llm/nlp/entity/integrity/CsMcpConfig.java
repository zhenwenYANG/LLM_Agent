package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CsMcpConfig {
    private Long id;
    private String config;
    private LocalDateTime updateTime;
} 