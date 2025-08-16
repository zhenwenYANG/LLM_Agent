package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.entity.integrity.CsChatMessageFeedback;
import com.llm.nlp.mapper.integrity.CsChatMessageFeedbackMapper;
import com.llm.nlp.service.integrity.CsChatMessageFeedbackService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CsChatMessageFeedbackServiceImpl implements CsChatMessageFeedbackService {

	@Resource
	private CsChatMessageFeedbackMapper feedbackMapper;

	@Override
	public boolean save(CsChatMessageFeedback feedback) {
		if (feedback.getCreateTime() == null) {
			feedback.setCreateTime(LocalDateTime.now());
		}
		// 优先尝试幂等保存：同一 userId+msgId 仅保留一条，更新 type
		return feedbackMapper.upsert(feedback) > 0;
	}

	@Override
	public List<CsChatMessageFeedback> findByMsgIds(List<String> msgIds) {
		return feedbackMapper.findByMsgIds(msgIds);
	}
}




