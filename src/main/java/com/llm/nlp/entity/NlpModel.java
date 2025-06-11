package com.llm.nlp.entity;

import lombok.Data;

@Data
public class NlpModel {
    private Integer id;
    private String modelId;
    private String modelName;
    private String group;
    private String apiUrl;
    private String apiKey;
} 