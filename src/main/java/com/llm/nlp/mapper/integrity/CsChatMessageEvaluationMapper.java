package com.llm.nlp.mapper.integrity;

import com.llm.nlp.dto.integrity.MessageEvaluationDto;
import com.llm.nlp.entity.integrity.CsChatMessageEvaluation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface CsChatMessageEvaluationMapper {
    int insert(CsChatMessageEvaluation record);

    int update(CsChatMessageEvaluation record);

    CsChatMessageEvaluation selectById(@Param("id") Long id);

    int deleteById(@Param("id") Long id);

    // 列出队列中的消息评估数据，联查日志用于展示
    List<MessageEvaluationDto> listByQueue(@Param("queueId") Long queueId,
                                           @Param("status") Integer status);

    // 根据消息ID与队列查询是否已存在（避免重复加入）
    CsChatMessageEvaluation findByMsgAndQueue(@Param("messageId") String messageId,
                                              @Param("queueId") Long queueId);

    // 查询待评估的模型评估记录（status=0且队列type=1）
    List<CsChatMessageEvaluation> findPendingModelEvaluations();

    // 统计评分分布（按维度和评估类型）
    List<Map<String, Object>> getScoreStatistics(@Param("start") LocalDateTime start,
                                                  @Param("end") LocalDateTime end,
                                                  @Param("dimensionIds") List<Long> dimensionIds,
                                                  @Param("evaluationType") String evaluationType,
                                                  @Param("modelIds") List<String> modelIds);

    // 统计评分区间分布
    List<Map<String, Object>> getScoreRangeDistribution(@Param("start") LocalDateTime start,
                                                         @Param("end") LocalDateTime end,
                                                         @Param("dimensionIds") List<Long> dimensionIds,
                                                         @Param("evaluationType") String evaluationType,
                                                         @Param("modelIds") List<String> modelIds);

    // 统计评分趋势（按时间）
    List<Map<String, Object>> getScoreTrend(@Param("start") LocalDateTime start,
                                            @Param("end") LocalDateTime end,
                                            @Param("dimensionIds") List<Long> dimensionIds,
                                            @Param("fmt") String fmt,
                                            @Param("evaluationType") String evaluationType,
                                            @Param("modelIds") List<String> modelIds);

    // 统计人工和模型评估数量
    Map<String, Object> getEvaluationCounts(@Param("start") LocalDateTime start,
                                           @Param("end") LocalDateTime end,
                                           @Param("evaluationType") String evaluationType,
                                           @Param("modelIds") List<String> modelIds);

    // 测试方法：获取原始评估数据
    List<Map<String, Object>> getTestRawData(@Param("start") LocalDateTime start,
                                            @Param("end") LocalDateTime end);
}


