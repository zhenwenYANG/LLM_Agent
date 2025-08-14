package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsChatMessageLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface CsChatMessageLogMapper {
	int insert(CsChatMessageLog log);

    // 基于时间范围、所选模型统计会话数量（period: month/day 由 fmt 控制）
    List<Map<String, Object>> countConversationsByPeriod(@Param("modelIds") List<String> modelIds,
                                                        @Param("start") LocalDateTime start,
                                                        @Param("end") LocalDateTime end,
                                                        @Param("fmt") String fmt);

	// 按会话名称分组统计消息数量
    List<Map<String, Object>> countMessagesByChatTopic(@Param("modelIds") List<String> modelIds,
                                                       @Param("start") LocalDateTime start,
                                                       @Param("end") LocalDateTime end);

    // 按周期统计消息数量（period: month/day 由 fmt 控制）
    List<Map<String, Object>> countMessagesByPeriod(@Param("modelIds") List<String> modelIds,
                                                    @Param("start") LocalDateTime start,
                                                    @Param("end") LocalDateTime end,
                                                    @Param("fmt") String fmt);

	// 按模型统计token数（模型名或智能体名）
    List<Map<String, Object>> sumTokensByModelOrAgent(@Param("modelIds") List<String> modelIds,
                                                     @Param("start") LocalDateTime start,
                                                     @Param("end") LocalDateTime end);

	// 按时间统计token总数（按天）
    List<Map<String, Object>> sumTokensByDate(@Param("modelIds") List<String> modelIds,
                                              @Param("start") LocalDateTime start,
                                              @Param("end") LocalDateTime end);

	// 按用户统计消息数
    List<Map<String, Object>> countMessagesByUser(@Param("modelIds") List<String> modelIds,
                                                 @Param("start") LocalDateTime start,
                                                 @Param("end") LocalDateTime end);
}


