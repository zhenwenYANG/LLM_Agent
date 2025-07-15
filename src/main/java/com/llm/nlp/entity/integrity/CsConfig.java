package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CsConfig {
    private Long id;
    private String config;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
} 