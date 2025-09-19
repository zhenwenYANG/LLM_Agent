package com.llm.nlp.service.integrity;

import com.llm.nlp.entity.integrity.CsChatMessageLog;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public interface CsChatMessageLogService {
	boolean add(CsChatMessageLog log);

    List<Map<String, Object>> countConversationsByPeriod(List<String> modelIds, LocalDateTime start, LocalDateTime end, String fmt);

    List<Map<String, Object>> countMessagesByChatTopic(List<String> modelIds, LocalDateTime start, LocalDateTime end);

    List<Map<String, Object>> countMessagesByPeriod(List<String> modelIds, LocalDateTime start, LocalDateTime end, String fmt);

    List<Map<String, Object>> sumTokensByModelOrAgent(List<String> modelIds, LocalDateTime start, LocalDateTime end);

    List<Map<String, Object>> sumTokensByDate(List<String> modelIds, LocalDateTime start, LocalDateTime end);

    List<Map<String, Object>> countMessagesByUser(List<String> modelIds, LocalDateTime start, LocalDateTime end);

    // 按用户统计token总数
    List<Map<String, Object>> sumTokensByUser(List<String> modelIds, LocalDateTime start, LocalDateTime end);

    // 点赞/踩趋势（按月/天）
    List<Map<String, Object>> feedbackTrendByPeriod(List<String> modelIds, LocalDateTime start, LocalDateTime end, String fmt);

    // 平均输出效率（token_rate）（按月/天）
    List<Map<String, Object>> avgTokenRateByPeriod(List<String> modelIds, LocalDateTime start, LocalDateTime end, String fmt);

    // 各模型首字时延分位统计
    List<Map<String, Object>> percentileDelayByModel(List<String> modelIds, LocalDateTime start, LocalDateTime end);

    // 首字时延分位趋势（按月/天）
    List<Map<String, Object>> percentileDelayTrendByPeriod(List<String> modelIds, LocalDateTime start, LocalDateTime end, String fmt);

    // 分页查询会话日志（包含当前用户反馈）
    List<CsChatMessageLog> page(String chatTopic, String chatId, LocalDateTime start, LocalDateTime end, String userId, int page, int size, String sortBy1, String sortBy2);

    // 不分页查询：根据用户、主题、时间范围
    List<CsChatMessageLog> listByUserAndFilter(String chatTopic, LocalDateTime start, LocalDateTime end, String userId);

    // 统计满足条件的总数
    int count(String chatTopic, String chatId, LocalDateTime start, LocalDateTime end, String userId);
}


