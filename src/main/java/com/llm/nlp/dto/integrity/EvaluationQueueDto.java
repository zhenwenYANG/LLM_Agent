package com.llm.nlp.dto.integrity;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class EvaluationQueueDto {
    private Long id;
    private String name;
    private String description;
    private List<DimensionDto> dimensions;
    private LocalDateTime createTime;
}