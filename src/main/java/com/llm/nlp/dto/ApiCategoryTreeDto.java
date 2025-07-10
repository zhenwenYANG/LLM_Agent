package com.llm.nlp.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ApiCategoryTreeDto {
    private Long id;
    private String categoryName;
    private Long parentId;
    private Integer sortOrder;
    private String description;
    private String user; // 用户字段
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private List<ApiCategoryTreeDto> children; // 子目录
    private List<ApiSimpleDto> apis; // 目录下的API列表
    
    @Data
    public static class ApiSimpleDto {
        private Long id;
        private String apiName;
        private String requestMethod; // 请求方法：GET/POST
        private String description; // 描述
    }
} 