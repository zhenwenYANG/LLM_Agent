package com.llm.nlp.dto;

import lombok.Data;
import java.util.List;

@Data
public class UpdateFieldDescriptionsDto {
    
    // 字段描述列表
    private List<FieldDescriptionDto> fieldDescriptions;
    
    @Data
    public static class FieldDescriptionDto {
        private String fieldName; // 字段名称
        private String fieldPath; // 字段路径(如: data.userInfo.userName)
        private String fieldDescription; // 用户添加的字段描述
        private String sourceType; // 参数来源类型 user/pool/default
        private String optionValues; // 当来源类型为 default 时的可选枚举值(JSON字符串)
    }
} 