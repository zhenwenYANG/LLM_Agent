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
import java.util.Map;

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

    @Override
    @Transactional
    public java.util.Map<String, java.util.List<String>> enqueueBatch(java.util.List<String> messageIds, Long queueId) {
        java.util.Map<String, java.util.List<String>> res = new java.util.HashMap<>();
        java.util.List<String> success = new java.util.ArrayList<>();
        java.util.List<String> fail = new java.util.ArrayList<>();
        res.put("success", success);
        res.put("fail", fail);

        // 基础校验
        if (queueId == null) {
            fail.add("queueId 不能为空");
            return res;
        }
        if (messageIds == null || messageIds.isEmpty()) {
            fail.add("messageIds 不能为空");
            return res;
        }
        CsEvaluationQueue q = queueMapper.selectById(queueId);
        if (q == null) {
            fail.add("队列不存在");
            return res;
        }

        for (String midRaw : messageIds) {
            String mid = midRaw == null ? null : midRaw.trim();
            if (mid == null || mid.isEmpty()) {
                fail.add(String.valueOf(midRaw) + ":messageId 不能为空");
                continue;
            }
            CsChatMessageEvaluation exists = evaluationMapper.findByMsgAndQueue(mid, queueId);
            if (exists != null) {
                fail.add(mid + ":该消息已在队列中");
                continue;
            }
            CsChatMessageEvaluation e = new CsChatMessageEvaluation();
            e.setMessageId(mid);
            e.setQueueId(queueId);
            e.setStatus(0);
            evaluationMapper.insert(e);
            success.add(mid);
        }
        return res;
    }

    @Override
    @Transactional
    public java.util.Map<String, java.util.List<String>> dequeueBatch(java.util.List<String> messageIds, Long queueId) {
        java.util.Map<String, java.util.List<String>> res = new java.util.HashMap<>();
        java.util.List<String> success = new java.util.ArrayList<>();
        java.util.List<String> fail = new java.util.ArrayList<>();
        res.put("success", success);
        res.put("fail", fail);

        // 基础校验
        if (queueId == null) {
            fail.add("queueId 不能为空");
            return res;
        }
        if (messageIds == null || messageIds.isEmpty()) {
            fail.add("messageIds 不能为空");
            return res;
        }

        java.util.List<Long> deleteIds = new java.util.ArrayList<>();

        for (String midRaw : messageIds) {
            String mid = midRaw == null ? null : midRaw.trim();
            if (mid == null || mid.isEmpty()) {
                fail.add(String.valueOf(midRaw) + ":messageId 不能为空");
                break;
            }
            CsChatMessageEvaluation exists = evaluationMapper.findByMsgAndQueue(mid, queueId);
            if (exists == null) {
                fail.add(mid + ":该消息不在队列中");
                break;
            }
            deleteIds.add(exists.getId());
            success.add(mid);
        }

        // 如果有失败，抛出 RuntimeException 触发事务回滚并返回
        if (!fail.isEmpty()) {
            // 清空 success 因为未真正执行删除
            success.clear();
            return res;
        }

        // 全部校验通过后再批量删除
        for (Long id : deleteIds) {
            evaluationMapper.deleteById(id);
        }
        return res;
    }

    // ====== 统计方法实现 ======

    @Override
    public List<Map<String, Object>> getScoreStatistics(LocalDateTime start, LocalDateTime end, List<Long> dimensionIds, String evaluationType, List<String> modelIds) {
        return evaluationMapper.getScoreStatistics(start, end, dimensionIds, evaluationType, modelIds);
    }

    @Override
    public List<Map<String, Object>> getScoreRangeDistribution(LocalDateTime start, LocalDateTime end, List<Long> dimensionIds, String evaluationType, List<String> modelIds) {
        return evaluationMapper.getScoreRangeDistribution(start, end, dimensionIds, evaluationType, modelIds);
    }

    @Override
    public List<Map<String, Object>> getScoreTrend(LocalDateTime start, LocalDateTime end, List<Long> dimensionIds, String period, String evaluationType, List<String> modelIds) {
        String fmt = resolveFmt(period);
        return evaluationMapper.getScoreTrend(start, end, dimensionIds, fmt, evaluationType, modelIds);
    }

    @Override
    public Map<String, Object> getEvaluationCounts(LocalDateTime start, LocalDateTime end, String evaluationType, List<String> modelIds) {
        return evaluationMapper.getEvaluationCounts(start, end, evaluationType, modelIds);
    }

    @Override
    public List<Map<String, Object>> getTestRawData(LocalDateTime start, LocalDateTime end) {
        return evaluationMapper.getTestRawData(start, end);
    }

    /**
     * 解析时间格式
     */
    private String resolveFmt(String period) {
        String p = period == null ? "month" : period.trim().toLowerCase();
        switch (p) {
            case "day":
                return "'%Y-%m-%d'";
            case "month":
                return "'%Y-%m'";
            default:
                throw new IllegalArgumentException("period 仅支持 month 或 day");
        }
    }
}


