package com.llm.nlp.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ApiFieldDescription {
    private Long id;
    private Long apiId; // 关联的API ID
    private String fieldName; // 字段名称
    private String fieldPath; // 字段路径(如: data.userInfo.userName)
    private String fieldDescription; // 用户添加的字段描述
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
} 