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
}


