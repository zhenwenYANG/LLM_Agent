package com.llm.nlp.service.integrity;

import com.llm.nlp.entity.integrity.CsChatMessageFeedback;

import java.util.List;

public interface CsChatMessageFeedbackService {
	boolean save(CsChatMessageFeedback feedback);
	List<CsChatMessageFeedback> findByMsgIds(List<String> msgIds);
	boolean deleteByMsgIdAndUserId(String msgId, String userId);
	int countByMsgIdAndUserId(String msgId, String userId);
}




