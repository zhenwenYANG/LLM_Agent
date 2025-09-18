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
    private Integer type; // 0=人工, 1=模型
    private LocalDateTime createTime;

    // 队列关联的消息列表（分页接口需要）
    private List<MessageEvaluationDto> messages;
}