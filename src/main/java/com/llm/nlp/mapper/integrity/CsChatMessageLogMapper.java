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

	// 按用户统计token总数
	List<Map<String, Object>> sumTokensByUser(@Param("modelIds") List<String> modelIds,
											  @Param("start") LocalDateTime start,
											  @Param("end") LocalDateTime end);

	// 点赞/踩趋势（按月/天）
	List<Map<String, Object>> feedbackTrendByPeriod(@Param("modelIds") List<String> modelIds,
													  @Param("start") LocalDateTime start,
													  @Param("end") LocalDateTime end,
													  @Param("fmt") String fmt);

	// 平均输出效率（token_rate）（按月/天）
    List<Map<String, Object>> avgTokenRateByPeriod(@Param("modelIds") List<String> modelIds,
                                                  @Param("start") LocalDateTime start,
                                                  @Param("end") LocalDateTime end,
                                                  @Param("fmt") String fmt);

    // 各模型首字时延分位统计
    List<Map<String, Object>> percentileDelayByModel(@Param("modelIds") List<String> modelIds,
                                                    @Param("start") LocalDateTime start,
                                                    @Param("end") LocalDateTime end);

    // 首字时延分位趋势（按月/天）
    List<Map<String, Object>> percentileDelayTrendByPeriod(@Param("modelIds") List<String> modelIds,
                                                          @Param("start") LocalDateTime start,
                                                          @Param("end") LocalDateTime end,
                                                          @Param("fmt") String fmt);

	// 分页查询会话日志，支持会话名称模糊、时间范围、会话ID精确
	List<CsChatMessageLog> selectByPage(@Param("chatTopic") String chatTopic,
										@Param("chatId") String chatId,
										@Param("start") LocalDateTime start,
										@Param("end") LocalDateTime end,
										@Param("userId") String userId,
										@Param("offset") int offset,
										@Param("limit") int limit,
										@Param("sortBy1") String sortBy1,
										@Param("sortBy2") String sortBy2);

	// 不分页查询：根据用户、主题、时间范围
	List<CsChatMessageLog> selectListByUserAndFilter(@Param("chatTopic") String chatTopic,
														 @Param("start") LocalDateTime start,
														 @Param("end") LocalDateTime end,
														 @Param("userId") String userId);

	// 统计会话日志数量（与分页查询条件一致）
	int countByFilter(@Param("chatTopic") String chatTopic,
					 @Param("chatId") String chatId,
					 @Param("start") LocalDateTime start,
					 @Param("end") LocalDateTime end,
					 @Param("userId") String userId);

	// 根据消息ID查询聊天记录
	CsChatMessageLog selectByMessageId(@Param("messageId") String messageId);
}


