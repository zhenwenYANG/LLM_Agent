package com.llm.nlp.dto.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MessageEvaluationDto {
    private Long id;
    private String messageId;
    private Long queueId;
    private String scoreJson;
    private String contentFix;
    private Integer status;
    private String evaluator;
    private LocalDateTime evaluateTime;

    // 附加展示字段
    private String chatId;      // 来自日志
    private String chatTopic;   // 来自日志
    private String inputMsg;    // 来自日志
    private String outputMsg;   // 来自日志
}


