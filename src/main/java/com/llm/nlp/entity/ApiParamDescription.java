package com.llm.nlp.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ApiParamDescription {
    private Long id;
    private Long apiId; // 关联的API ID
    private String fieldName; // 字段名称
    private String fieldPath; // 字段路径(如: data.userInfo.userName)
    private String fieldDescription; // 用户添加的字段描述
    /** 字段来源类型: user/pool/default */
    private String sourceType;
    /** 当来源类型为 default 时的可选枚举值(JSON字符串，如: [{"key":"","value":""}]) */
    private String optionValues;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
} 