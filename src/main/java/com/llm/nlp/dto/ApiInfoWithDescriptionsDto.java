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
    private Integer isParallel; // 是否并行 0/1
    private Integer isDisplay; // 是否展示 0/1
    private String resultExtract; // 结果提取规则(JSON)
    private Long categoryId; // 所属目录ID（可选）
    
    // 字段描述列表（返回参数描述）
    private List<FieldDescriptionDto> fieldDescriptions;
    
    // 参数描述列表（入参描述）
    private List<FieldDescriptionDto> paramDescriptions;

    // 依赖列表
    private List<DependencyDto> dependencies;
    
    @Data
    public static class FieldDescriptionDto {
        private String fieldName; // 字段名称
        private String fieldPath; // 字段路径(如: data.userInfo.userName)
        private String fieldDescription; // 用户添加的字段描述
        private String sourceType; // 参数来源类型 user/pool/default
        private String optionValues; // 当来源类型为 default 时的可选枚举值(JSON字符串)
    }

    @Data
    public static class DependencyDto {
        private Long dependsOn; // 依赖的 API ID
        private Integer required; // 1 必需 0 可选
    }
} 