package com.llm.nlp.dto;

import lombok.Data;
import java.util.List;

@Data
public class ApiCategoryBindDto {
    private Long apiId;
    private Long categoryId; // 绑定到指定目录
} 