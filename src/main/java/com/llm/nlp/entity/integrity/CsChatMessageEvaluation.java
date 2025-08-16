package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CsChatMessageEvaluation {
    private Long id;
    private String messageId; // 对应 cs_chat_message_log.msg_id
    private Long queueId;     // 对应 cs_evaluation_queue.id
    private String scoreJson; // 维度打分JSON（存储JSON字符串）
    private String contentFix; // 内容修复
    private Integer status;   // 0=待评估 1=已评估
    private String evaluator; // 评估人（userId 或用户名）
    private LocalDateTime evaluateTime; // 评估时间
}


