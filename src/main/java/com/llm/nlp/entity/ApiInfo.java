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
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
} 