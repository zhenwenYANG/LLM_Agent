package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsChatMessageFeedback;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CsChatMessageFeedbackMapper {
	int insert(CsChatMessageFeedback feedback);
	int upsert(@Param("feedback") CsChatMessageFeedback feedback);
	List<CsChatMessageFeedback> findByMsgIds(@Param("msgIds") List<String> msgIds);
	int deleteByMsgIdAndUserId(@Param("msgId") String msgId, @Param("userId") String userId);
	int countByMsgIdAndUserId(@Param("msgId") String msgId, @Param("userId") String userId);
}




