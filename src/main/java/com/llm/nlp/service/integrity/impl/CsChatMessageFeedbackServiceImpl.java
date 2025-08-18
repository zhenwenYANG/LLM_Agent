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
		// 改为纯插入，由唯一约束保证一次性
		return feedbackMapper.insert(feedback) > 0;
	}

	@Override
	public List<CsChatMessageFeedback> findByMsgIds(List<String> msgIds) {
		return feedbackMapper.findByMsgIds(msgIds);
	}

	@Override
	public boolean deleteByMsgIdAndUserId(String msgId, String userId) {
		return feedbackMapper.deleteByMsgIdAndUserId(msgId, userId) > 0;
	}

	@Override
	public int countByMsgIdAndUserId(String msgId, String userId) {
		return feedbackMapper.countByMsgIdAndUserId(msgId, userId);
	}
}