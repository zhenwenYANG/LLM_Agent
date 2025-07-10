package com.llm.nlp.dto;

import lombok.Data;
import java.util.List;

@Data
public class ApiCategoryTreeResponseDto {
    private List<ApiCategoryTreeDto> categoryTree; // 目录树
    private List<UnboundApiDto> unboundApis; // 未绑定的API列表
    
    @Data
    public static class UnboundApiDto {
        private Long id;
        private String apiName;
        private String requestMethod; // 请求方法：GET/POST
        private String description; // 描述
    }
} 