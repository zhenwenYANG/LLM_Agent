package com.llm.nlp.service.integrity.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.llm.nlp.entity.integrity.CsChatMessageEvaluation;
import com.llm.nlp.entity.integrity.CsChatMessageLog;
import com.llm.nlp.entity.integrity.CsEvaluationDimension;
import com.llm.nlp.entity.integrity.CsEvaluationQueue;
import com.llm.nlp.mapper.integrity.CsChatMessageEvaluationMapper;
import com.llm.nlp.mapper.integrity.CsChatMessageLogMapper;
import com.llm.nlp.service.integrity.CsEvaluationDimensionService;
import com.llm.nlp.service.integrity.CsEvaluationQueueService;
import com.llm.nlp.service.integrity.GeneralModelService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 模型评估定时任务调度器
 * 定时查询待评估的模型评估记录，调用大模型进行评估并更新结果
 */
@Slf4j
@Component
public class ModelEvaluationScheduler {

    @Resource
    private CsChatMessageEvaluationMapper evaluationMapper;

    @Resource
    private CsChatMessageLogMapper logMapper;

    @Resource
    private CsEvaluationQueueService queueService;

    @Resource
    private CsEvaluationDimensionService dimensionService;

    @Resource
    private GeneralModelService generalModelService;

    @Resource
    private ObjectMapper objectMapper;

    @Value("${model.evaluation.scheduler.enabled:true}")
    private boolean enabled;

    @Value("${model.evaluation.scheduler.batch-size:5}")
    private int batchSize;

    /**
     * 每分钟执行一次模型评估任务
     */
    @Scheduled(fixedDelayString = "${model.evaluation.scheduler.fixed-delay-ms:60000}")
    public void processModelEvaluations() {
        if (!enabled) {
            return;
        }

        try {
            // 1. 查询待评估的模型评估记录
            List<CsChatMessageEvaluation> pendingEvaluations = evaluationMapper.findPendingModelEvaluations();
            if (pendingEvaluations == null || pendingEvaluations.isEmpty()) {
                log.debug("没有待评估的模型评估记录");
                return;
            }

            log.info("发现 {} 条待评估的模型评估记录", pendingEvaluations.size());

            // 2. 批量处理，避免一次处理过多
            int processedCount = 0;
            for (CsChatMessageEvaluation evaluation : pendingEvaluations) {
                if (processedCount >= batchSize) {
                    log.info("本轮已处理 {} 条记录，下次继续处理剩余记录", processedCount);
                    break;
                }

                try {
                    processEvaluation(evaluation);
                    processedCount++;
                } catch (Exception e) {
                    log.error("处理评估记录失败: id={}, messageId={}, queueId={}", 
                             evaluation.getId(), evaluation.getMessageId(), evaluation.getQueueId(), e);
                }
            }

            log.info("本轮共处理了 {} 条评估记录", processedCount);

        } catch (Exception e) {
            log.error("模型评估定时任务执行失败", e);
        }
    }

    /**
     * 处理单个评估记录
     */
    private void processEvaluation(CsChatMessageEvaluation evaluation) {
        // 1. 获取聊天记录
        CsChatMessageLog messageLog = logMapper.selectByMessageId(evaluation.getMessageId());
        if (messageLog == null) {
            log.warn("未找到消息记录: messageId={}", evaluation.getMessageId());
            return;
        }

        // 2. 获取评估队列信息
        CsEvaluationQueue queue = queueService.getById(evaluation.getQueueId());
        if (queue == null) {
            log.warn("未找到评估队列: queueId={}", evaluation.getQueueId());
            return;
        }

        // 3. 获取评估维度信息
        List<CsEvaluationDimension> dimensions = getDimensionsByQueue(queue);
        if (dimensions == null || dimensions.isEmpty()) {
            log.warn("评估队列没有配置评估维度: queueId={}", evaluation.getQueueId());
            return;
        }

        // 4. 构造评估文本
        String evaluationText = buildEvaluationText(messageLog, dimensions);

        // 5. 调用大模型进行评估
        String modelResponse;
        try {
            modelResponse = generalModelService.handleTask("evaluation", evaluationText, null);
        } catch (Exception e) {
            log.error("调用大模型评估失败: evaluationId={}", evaluation.getId(), e);
            return;
        }

        // 6. 解析评估结果
        String scoreJson = parseEvaluationResult(modelResponse, dimensions);
        if (scoreJson == null) {
            log.error("解析大模型评估结果失败: evaluationId={}, response={}", evaluation.getId(), modelResponse);
            return;
        }

        // 7. 更新评估记录
        updateEvaluationResult(evaluation.getId(), scoreJson);
        
        log.info("成功完成模型评估: evaluationId={}, messageId={}", evaluation.getId(), evaluation.getMessageId());
    }

    /**
     * 根据队列获取评估维度列表
     */
    private List<CsEvaluationDimension> getDimensionsByQueue(CsEvaluationQueue queue) {
        if (queue.getDimensionIds() == null || queue.getDimensionIds().trim().isEmpty()) {
            return new ArrayList<>();
        }

        List<CsEvaluationDimension> dimensions = new ArrayList<>();
        String[] dimensionIdArray = queue.getDimensionIds().split(",");
        
        for (String dimensionIdStr : dimensionIdArray) {
            dimensionIdStr = dimensionIdStr.trim();
            if (!dimensionIdStr.isEmpty()) {
                try {
                    Long dimensionId = Long.valueOf(dimensionIdStr);
                    CsEvaluationDimension dimension = dimensionService.getById(dimensionId);
                    if (dimension != null) {
                        dimensions.add(dimension);
                    }
                } catch (NumberFormatException e) {
                    log.warn("评估队列配置的维度ID格式错误: {}", dimensionIdStr);
                }
            }
        }
        
        return dimensions;
    }

    /**
     * 构造评估文本
     */
    private String buildEvaluationText(CsChatMessageLog messageLog, List<CsEvaluationDimension> dimensions) {
        StringBuilder sb = new StringBuilder();
        
        // 评估维度信息
        sb.append("请根据以下评估维度对这段对话进行评估：\n\n");
        sb.append("评估维度：\n");
        for (CsEvaluationDimension dimension : dimensions) {
            sb.append("- ").append(dimension.getName()).append("（维度ID：").append(dimension.getId()).append("）\n");
        }
        
        sb.append("\n对话内容：\n");
        sb.append("用户输入：").append(messageLog.getInputMsg() != null ? messageLog.getInputMsg() : "").append("\n");
        sb.append("模型回复：").append(messageLog.getOutputMsg() != null ? messageLog.getOutputMsg() : "").append("\n");
        
        sb.append("\n请严格按照JSON格式输出评分结果，示例：\n");
        sb.append("[{\"dimensionId\": 1, \"score\": 4}, {\"dimensionId\": 2, \"score\": 3}]");
        
        return sb.toString();
    }

    /**
     * 解析大模型评估结果
     */
    private String parseEvaluationResult(String modelResponse, List<CsEvaluationDimension> dimensions) {
        try {
            // 尝试从响应中提取JSON部分
            String jsonStr = extractJsonFromResponse(modelResponse);
            if (jsonStr == null) {
                return null;
            }

            // 解析JSON
            JsonNode jsonNode = objectMapper.readTree(jsonStr);
            if (!jsonNode.isArray()) {
                return null;
            }

            // 验证评分结果的正确性
            if (!validateScores(jsonNode, dimensions)) {
                return null;
            }

            return jsonStr;
        } catch (JsonProcessingException e) {
            log.error("解析JSON失败: {}", modelResponse, e);
            return null;
        }
    }

    /**
     * 从模型响应中提取JSON部分
     */
    private String extractJsonFromResponse(String response) {
        if (response == null || response.trim().isEmpty()) {
            return null;
        }

        // 查找JSON数组的开始和结束位置
        int startIndex = response.indexOf('[');
        int endIndex = response.lastIndexOf(']');
        
        if (startIndex != -1 && endIndex != -1 && endIndex > startIndex) {
            return response.substring(startIndex, endIndex + 1);
        }
        
        return null;
    }

    /**
     * 验证评分结果
     */
    private boolean validateScores(JsonNode scoresNode, List<CsEvaluationDimension> dimensions) {
        if (scoresNode.size() != dimensions.size()) {
            return false;
        }

        for (int i = 0; i < scoresNode.size(); i++) {
            JsonNode scoreItem = scoresNode.get(i);
            if (!scoreItem.isObject()) {
                return false;
            }

            JsonNode dimensionIdNode = scoreItem.get("dimensionId");
            JsonNode scoreNode = scoreItem.get("score");

            if (dimensionIdNode == null || !dimensionIdNode.canConvertToLong() ||
                scoreNode == null || !scoreNode.isNumber()) {
                return false;
            }

            // 验证分数范围（0-5）
            double score = scoreNode.asDouble();
            if (score < 0 || score > 5) {
                return false;
            }

            // 验证维度ID是否在配置的维度中
            long dimensionId = dimensionIdNode.asLong();
            boolean found = dimensions.stream().anyMatch(d -> d.getId().equals(dimensionId));
            if (!found) {
                return false;
            }
        }

        return true;
    }

    /**
     * 更新评估结果
     */
    private void updateEvaluationResult(Long evaluationId, String scoreJson) {
        CsChatMessageEvaluation updateRecord = new CsChatMessageEvaluation();
        updateRecord.setId(evaluationId);
        updateRecord.setScoreJson(scoreJson);
        updateRecord.setStatus(1); // 已评估
        updateRecord.setEvaluateTime(LocalDateTime.now());
        // evaluator 不填，因为是模型评估

        evaluationMapper.update(updateRecord);
    }
}
