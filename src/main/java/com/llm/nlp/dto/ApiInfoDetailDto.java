package com.llm.nlp.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ApiInfoDetailDto {
    
    // API基本信息
    private Long id;
    private String apiName;
    private String requestUrl;
    private String requestMethod;
    private String requestBody;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    
    // 字段描述列表
    private List<FieldDescriptionDetailDto> fieldDescriptions;
    
    @Data
    public static class FieldDescriptionDetailDto {
        private Long id;
        private String fieldName;
        private String fieldPath;
        private String fieldDescription;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
    }
} 