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
    private Integer isDisplay; // 是否展示 0/1
    private Long categoryId; // 所属目录ID（可选）
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    
    // 字段描述列表（返回参数描述）
    private List<FieldDescriptionDetailDto> fieldDescriptions;
    
    // 参数描述列表（入参描述）
    private List<FieldDescriptionDetailDto> paramDescriptions;
    
    // 依赖列表
    private List<DependencyDetailDto> dependencies;
    
    @Data
    public static class FieldDescriptionDetailDto {
        private Long id;
        private String fieldName;
        private String fieldPath;
        private String fieldDescription;
        private String sourceType;
        private String optionValues;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
    }

    @Data
    public static class DependencyDetailDto {
        private Long dependsOn;
        private Integer required;
        private String apiName; // 依赖API名称
    }
} 