package com.llm.nlp.entity;

import lombok.Data;

/**
 * API 依赖关系表实体
 */
@Data
public class ApiDependency {
    private Long id;
    /** 当前 API ID */
    private Long apiId;
    /** 依赖的 API ID */
    private Long dependsOn;
    /** 是否必需：1-必需 0-可选 */
    private Integer required;
}
