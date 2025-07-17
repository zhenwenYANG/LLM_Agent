package com.llm.nlp.dto.integrity;

import lombok.Data;

@Data
public class AgentDto {
    private Long id;
    
    private String name;
    
    private String imageUrl;
    
    private String description;
    
    private String prompt;
} 