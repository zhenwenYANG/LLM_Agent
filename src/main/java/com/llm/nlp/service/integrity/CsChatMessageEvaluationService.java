package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.MessageEvaluationDto;
import com.llm.nlp.entity.integrity.CsChatMessageEvaluation;

import java.util.List;

public interface CsChatMessageEvaluationService {

    // 将消息加入指定队列（若已存在则返回错误信息字符串）
    String enqueue(String messageId, Long queueId);

    // 批量将多条消息加入指定队列，返回成功与失败列表
    java.util.Map<String, java.util.List<String>> enqueueBatch(java.util.List<String> messageIds, Long queueId);

    // 批量将多条消息从指定队列移除
    java.util.Map<String, java.util.List<String>> dequeueBatch(java.util.List<String> messageIds, Long queueId);

    // 对队列中的消息进行打分编辑
    String scoreAndUpdate(Long id, String scoreJson, String contentFix, Integer status, String evaluator);

    // 展示指定队列的消息（可选按状态过滤）
    List<MessageEvaluationDto> listByQueue(Long queueId, Integer status);

    CsChatMessageEvaluation getById(Long id);
}


