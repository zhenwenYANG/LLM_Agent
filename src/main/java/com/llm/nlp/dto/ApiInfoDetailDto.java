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
    private String user; // 所属用户
    private String header; // 请求头字段(JSON格式)
    private String description; // API描述
    private Long categoryId; // 所属目录ID（可选）
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    
    // 字段描述列表（返回参数描述）
    private List<FieldDescriptionDetailDto> fieldDescriptions;
    
    // 参数描述列表（入参描述）
    private List<FieldDescriptionDetailDto> paramDescriptions;
    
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