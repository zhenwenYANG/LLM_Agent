package com.llm.nlp.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ApiAllDescriptionsDto {
    
    private Long apiId;
    private String apiName;
    
    // 字段描述列表（返回参数描述）
    private List<DescriptionDetailDto> fieldDescriptions;
    
    // 参数描述列表（入参描述）
    private List<DescriptionDetailDto> paramDescriptions;
    
    @Data
    public static class DescriptionDetailDto {
        private Long id;
        private String fieldName;
        private String fieldPath;
        private String fieldDescription;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
    }
} 