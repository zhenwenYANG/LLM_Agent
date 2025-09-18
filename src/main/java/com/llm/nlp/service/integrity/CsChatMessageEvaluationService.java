package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.MessageEvaluationDto;
import com.llm.nlp.entity.integrity.CsChatMessageEvaluation;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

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

    // ====== 统计接口 ======
    
    // 获取评分统计（按维度和评估类型）
    List<Map<String, Object>> getScoreStatistics(LocalDateTime start, LocalDateTime end, List<Long> dimensionIds, String evaluationType, List<String> modelIds);

    // 获取评分区间分布
    List<Map<String, Object>> getScoreRangeDistribution(LocalDateTime start, LocalDateTime end, List<Long> dimensionIds, String evaluationType, List<String> modelIds);

    // 获取评分趋势（按时间）
    List<Map<String, Object>> getScoreTrend(LocalDateTime start, LocalDateTime end, List<Long> dimensionIds, String period, String evaluationType, List<String> modelIds);

    // 获取人工和模型评估数量
    Map<String, Object> getEvaluationCounts(LocalDateTime start, LocalDateTime end, String evaluationType, List<String> modelIds);

    // 测试方法：获取原始评估数据
    List<Map<String, Object>> getTestRawData(LocalDateTime start, LocalDateTime end);
}


