package com.llm.nlp.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ApiInfo {
    private Long id;
    private String apiName;
    private String requestUrl;
    private String requestMethod; // GET/POST
    private String requestBody; // POST请求时的body数据(JSON格式)
    private String user; // 所属用户
    private String header; // 请求头字段(JSON格式)
    private String description; // API描述

    /** 是否可并行执行：0-串行 1-并行 */
    private Integer isParallel;

    /** 是否展示：0-不展示 1-展示 */
    private Integer isDisplay;

    /** 结果字段提取规则(JSON) */
    private String resultExtract;
    
    // @Transient - 该字段不持久化到数据库，仅用于传输
    private transient Long categoryId; // 所属目录ID（可选）
    
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
} 