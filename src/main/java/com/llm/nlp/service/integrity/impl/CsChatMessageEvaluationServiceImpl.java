package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.MessageEvaluationDto;
import com.llm.nlp.entity.integrity.CsChatMessageEvaluation;
import com.llm.nlp.entity.integrity.CsEvaluationQueue;
import com.llm.nlp.mapper.integrity.CsChatMessageEvaluationMapper;
import com.llm.nlp.mapper.integrity.CsChatMessageLogMapper;
import com.llm.nlp.mapper.integrity.CsEvaluationQueueMapper;
import com.llm.nlp.service.integrity.CsChatMessageEvaluationService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CsChatMessageEvaluationServiceImpl implements CsChatMessageEvaluationService {

    @Resource
    private CsChatMessageEvaluationMapper evaluationMapper;

    @Resource
    private CsEvaluationQueueMapper queueMapper;

    @Resource
    private CsChatMessageLogMapper logMapper;

    @Override
    @Transactional
    public String enqueue(String messageId, Long queueId) {
        if (messageId == null || messageId.isEmpty()) {
            return "messageId 不能为空";
        }
        if (queueId == null) {
            return "queueId 不能为空";
        }
        CsEvaluationQueue q = queueMapper.selectById(queueId);
        if (q == null) {
            return "队列不存在";
        }
        CsChatMessageEvaluation exists = evaluationMapper.findByMsgAndQueue(messageId, queueId);
        if (exists != null) {
            return "该消息已在队列中";
        }
        CsChatMessageEvaluation e = new CsChatMessageEvaluation();
        e.setMessageId(messageId);
        e.setQueueId(queueId);
        e.setStatus(0);
        evaluationMapper.insert(e);
        return null;
    }

    @Override
    @Transactional
    public String scoreAndUpdate(Long id, String scoreJson, String contentFix, Integer status, String evaluator) {
        if (id == null) return "id 不能为空";
        CsChatMessageEvaluation db = evaluationMapper.selectById(id);
        if (db == null) return "记录不存在";
        CsChatMessageEvaluation upd = new CsChatMessageEvaluation();
        upd.setId(id);
        upd.setScoreJson(scoreJson);
        upd.setContentFix(contentFix);
        if (status != null) upd.setStatus(status);
        if (evaluator != null && !evaluator.isEmpty()) upd.setEvaluator(evaluator);
        upd.setEvaluateTime(LocalDateTime.now());
        evaluationMapper.update(upd);
        return null;
    }

    @Override
    public List<MessageEvaluationDto> listByQueue(Long queueId, Integer status) {
        return evaluationMapper.listByQueue(queueId, status);
    }

    @Override
    public CsChatMessageEvaluation getById(Long id) {
        return evaluationMapper.selectById(id);
    }
}


