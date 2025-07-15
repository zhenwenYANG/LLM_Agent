package com.llm.nlp.dto.integrity;

import lombok.Data;

@Data
public class ProviderModelDto {
    private Long id;
    private Long providerId;
    private String modelId;
}