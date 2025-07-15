package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ProviderModel {
    private Long id;
    private Long providerId;
    private String modelId;
    private LocalDateTime createTime;
}