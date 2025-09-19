package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.entity.integrity.CsChatMessageLog;
import com.llm.nlp.mapper.integrity.CsChatMessageLogMapper;
import com.llm.nlp.service.integrity.CsChatMessageLogService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class CsChatMessageLogServiceImpl implements CsChatMessageLogService {

	@Resource
	private CsChatMessageLogMapper logMapper;

	@Override
	public boolean add(CsChatMessageLog log) {
		if (log.getCreateTime() == null) {
			log.setCreateTime(LocalDateTime.now());
		}
		// 计算回复耗时(s)
		if (log.getReplyDurationSeconds() == null &&
				log.getTokenRate() != null &&
				log.getTokenRate().doubleValue() > 0 &&
				log.getOutputToken() != null) {
			log.setReplyDurationSeconds(
				java.math.BigDecimal.valueOf(log.getOutputToken())
						.divide(log.getTokenRate(), java.math.RoundingMode.HALF_UP)
			);
		}
		return logMapper.insert(log) > 0;
	}

	@Override
    public List<Map<String, Object>> countConversationsByPeriod(java.util.List<String> modelIds, LocalDateTime start, LocalDateTime end, String fmt) {
        return logMapper.countConversationsByPeriod(modelIds, start, end, fmt);
	}

	@Override
    public List<Map<String, Object>> countMessagesByChatTopic(java.util.List<String> modelIds, LocalDateTime start, LocalDateTime end) {
        return logMapper.countMessagesByChatTopic(modelIds, start, end);
	}

	@Override
    public List<Map<String, Object>> countMessagesByPeriod(java.util.List<String> modelIds, LocalDateTime start, LocalDateTime end, String fmt) {
        return logMapper.countMessagesByPeriod(modelIds, start, end, fmt);
	}

	@Override
    public List<Map<String, Object>> sumTokensByModelOrAgent(java.util.List<String> modelIds, LocalDateTime start, LocalDateTime end) {
        return logMapper.sumTokensByModelOrAgent(modelIds, start, end);
	}

	@Override
    public List<Map<String, Object>> sumTokensByDate(java.util.List<String> modelIds, LocalDateTime start, LocalDateTime end) {
        return logMapper.sumTokensByDate(modelIds, start, end);
	}

	@Override
    public List<Map<String, Object>> countMessagesByUser(java.util.List<String> modelIds, LocalDateTime start, LocalDateTime end) {
        return logMapper.countMessagesByUser(modelIds, start, end);
    }

	@Override
	public List<Map<String, Object>> sumTokensByUser(java.util.List<String> modelIds, LocalDateTime start, LocalDateTime end) {
		return logMapper.sumTokensByUser(modelIds, start, end);
	}

	@Override
	public List<Map<String, Object>> feedbackTrendByPeriod(java.util.List<String> modelIds, LocalDateTime start, LocalDateTime end, String fmt) {
		return logMapper.feedbackTrendByPeriod(modelIds, start, end, fmt);
	}

	@Override
    public List<Map<String, Object>> avgTokenRateByPeriod(java.util.List<String> modelIds, LocalDateTime start, LocalDateTime end, String fmt) {
        return logMapper.avgTokenRateByPeriod(modelIds, start, end, fmt);
    }

    @Override
    public List<Map<String, Object>> percentileDelayByModel(java.util.List<String> modelIds, LocalDateTime start, LocalDateTime end) {
        return logMapper.percentileDelayByModel(modelIds, start, end);
    }

    @Override
    public List<Map<String, Object>> percentileDelayTrendByPeriod(java.util.List<String> modelIds, LocalDateTime start, LocalDateTime end, String fmt) {
        return logMapper.percentileDelayTrendByPeriod(modelIds, start, end, fmt);
    }
	
	@Override
	public List<CsChatMessageLog> page(String chatTopic, String chatId, LocalDateTime start, LocalDateTime end, String userId, int page, int size, String sortBy1, String sortBy2) {
		int offset = (page - 1) * size;
		return logMapper.selectByPage(chatTopic, chatId, start, end, userId, offset, size, sortBy1, sortBy2);
	}

	@Override
	public List<CsChatMessageLog> listByUserAndFilter(String chatTopic, LocalDateTime start, LocalDateTime end, String userId) {
		return logMapper.selectListByUserAndFilter(chatTopic, start, end, userId);
	}

	@Override
	public int count(String chatTopic, String chatId, LocalDateTime start, LocalDateTime end, String userId) {
		return logMapper.countByFilter(chatTopic, chatId, start, end, userId);
	}
}


