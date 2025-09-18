package com.llm.nlp.mapper.integrity;

import com.llm.nlp.dto.integrity.MessageEvaluationDto;
import com.llm.nlp.entity.integrity.CsChatMessageEvaluation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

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
}


