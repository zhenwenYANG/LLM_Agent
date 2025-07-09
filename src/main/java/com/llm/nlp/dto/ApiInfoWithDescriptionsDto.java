package com.llm.nlp.dto;

import lombok.Data;
import java.util.List;

@Data
public class ApiInfoWithDescriptionsDto {
    
    // API基本信息
    private String apiName;
    private String requestUrl;
    private String requestMethod; // GET/POST
    private String requestBody; // POST请求时的body数据(JSON格式)
    private String user; // 所属用户
    private String header; // 请求头字段(JSON格式)
    private String description; // API描述
    private Long categoryId; // 所属目录ID（可选）
    
    // 字段描述列表（返回参数描述）
    private List<FieldDescriptionDto> fieldDescriptions;
    
    // 参数描述列表（入参描述）
    private List<FieldDescriptionDto> paramDescriptions;
    
    @Data
    public static class FieldDescriptionDto {
        private String fieldName; // 字段名称
        private String fieldPath; // 字段路径(如: data.userInfo.userName)
        private String fieldDescription; // 用户添加的字段描述
    }
} 