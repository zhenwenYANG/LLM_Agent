package com.llm.nlp.dto.integrity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;

@Data
public class AgentDto {
    private Long id;
    
    private String name;
    
    private String imageUrl;
    
    private String description;
    
    private String prompt;

    private List<GroupInfo> groups;

    private List<TemplateDto> templates;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GroupInfo {
        private Long id;
        private String groupName;
    }
} 