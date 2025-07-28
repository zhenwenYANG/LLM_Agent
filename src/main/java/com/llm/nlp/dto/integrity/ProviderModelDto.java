package com.llm.nlp.dto.integrity;

import lombok.Data;

@Data
public class ProviderModelDto {
    private Long id;
    private Long providerId;
    private String modelId;
    private String group;
    private String modelName;
    private String apiKey;
    private String imageUrl;    // 图片地址
}