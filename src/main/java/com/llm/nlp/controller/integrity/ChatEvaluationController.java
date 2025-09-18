package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.entity.integrity.CsEvaluationDimension;
import com.llm.nlp.entity.integrity.CsEvaluationQueue;
import com.llm.nlp.dto.integrity.EvaluationQueueDto;
import com.llm.nlp.dto.integrity.MessageEvaluationDto;
import com.llm.nlp.service.integrity.CsEvaluationDimensionService;
import com.llm.nlp.service.integrity.CsEvaluationQueueService;
import com.llm.nlp.service.integrity.CsChatMessageEvaluationService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import com.llm.nlp.util.JwtUtil;

@RestController
@RequestMapping("/api/integrity/chat-evaluation")
public class ChatEvaluationController {

	@Resource
	private CsEvaluationDimensionService evaluationDimensionService;

	@Resource
	private CsEvaluationQueueService evaluationQueueService;

	@Resource
	private CsChatMessageEvaluationService messageEvaluationService;

	@Resource
	private ObjectMapper objectMapper;

	@Resource
	private JwtUtil jwtUtil;

	@PostMapping("/dimension")
	public ApiResult<Boolean> add(@RequestBody CsEvaluationDimension record) {
		String err = evaluationDimensionService.add(record);
		return err == null ? ApiResult.success(true, "创建成功") : ApiResult.error(err);
	}

	@PutMapping("/dimension/{id}")
	public ApiResult<Boolean> update(@PathVariable Long id, @RequestBody CsEvaluationDimension record) {
		record.setId(id);
		String err = evaluationDimensionService.update(record);
		return err == null ? ApiResult.success(true, "更新成功") : ApiResult.error(err);
	}

	@DeleteMapping("/dimension/{id}")
	public ApiResult<Boolean> delete(@PathVariable Long id) {
		String err = evaluationDimensionService.delete(id);
		return err == null ? ApiResult.success(true, "删除成功") : ApiResult.error(err);
	}

	@GetMapping("/dimension/{id}")
	public ApiResult<CsEvaluationDimension> getById(@PathVariable Long id) {
		return ApiResult.success(evaluationDimensionService.getById(id));
	}

	@GetMapping("/dimension/list")
	public ApiResult<List<CsEvaluationDimension>> list(@RequestParam(required = false) String name) {
		return ApiResult.success(evaluationDimensionService.listAll(name));
	}

	// 评估队列 CRUD
	@PostMapping("/queue")
	public ApiResult<Boolean> addQueue(@RequestBody CsEvaluationQueue record) {
		String err = evaluationQueueService.add(record);
		return err == null ? ApiResult.success(true, "创建成功") : ApiResult.error(err);
	}

	@PutMapping("/queue/{id}")
	public ApiResult<Boolean> updateQueue(@PathVariable Long id, @RequestBody CsEvaluationQueue record) {
		record.setId(id);
		String err = evaluationQueueService.update(record);
		return err == null ? ApiResult.success(true, "更新成功") : ApiResult.error(err);
	}

	@DeleteMapping("/queue/{id}")
	public ApiResult<Boolean> deleteQueue(@PathVariable Long id) {
		String err = evaluationQueueService.delete(id);
		return err == null ? ApiResult.success(true, "删除成功") : ApiResult.error(err);
	}

	@GetMapping("/queue/{id}")
	public ApiResult<EvaluationQueueDto> getQueue(@PathVariable Long id) {
		return ApiResult.success(evaluationQueueService.getDetail(id));
	}

	@GetMapping("/queue/list")
	public ApiResult<List<EvaluationQueueDto>> listQueues(@RequestParam(required = false) String name,
														   @RequestParam(required = false) Integer type) {
		return ApiResult.success(evaluationQueueService.listAll(name, type));
	}

	// 分页列表（保留原有list接口）
	@GetMapping("/queue/page")
	public ApiResult<java.util.Map<String, Object>> pageQueues(
			@RequestParam(required = false) String name,
			@RequestParam(required = false) Integer type,
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "10") int size) {
		List<EvaluationQueueDto> list = evaluationQueueService.page(name, type, page, size);
		int total = evaluationQueueService.count(name, type);
		java.util.Map<String, Object> res = new java.util.HashMap<>();
		res.put("list", list);
		res.put("total", total);
		res.put("page", page);
		res.put("size", size);
		return ApiResult.success(res);
	}

	// ====== 消息加入队列 ======
    @PostMapping("/queue/enqueue")
    public ApiResult<?> enqueue(@RequestBody Map<String, Object> payload) {
        Object queueIdObj = payload.get("queueId");
        if (queueIdObj == null) {
            return ApiResult.error("queueId 不能为空");
        }
        Long queueId;
        try {
            queueId = Long.valueOf(String.valueOf(queueIdObj));
        } catch (NumberFormatException e) {
            return ApiResult.error("queueId 非法");
        }

        Object idsObj = payload.get("messageIds");
        if (idsObj == null) {
            return ApiResult.error("messageIds 不能为空");
        }

        java.util.List<String> messageIds;
        if (idsObj instanceof java.util.Collection) {
            messageIds = new java.util.ArrayList<>();
            for (Object o : (java.util.Collection<?>) idsObj) {
                messageIds.add(String.valueOf(o));
            }
        } else if (idsObj instanceof String) {
            messageIds = java.util.Arrays.asList(String.valueOf(idsObj).split(","));
        } else {
            return ApiResult.error("messageIds 类型不支持");
        }

        try {
            @SuppressWarnings("unchecked")
            java.util.Map<String, java.util.List<String>> result =
                    (java.util.Map<String, java.util.List<String>>) messageEvaluationService.enqueueBatch(messageIds, queueId);

            java.util.List<String> fail = result.get("fail");
            if (fail != null && !fail.isEmpty()) {
                return ApiResult.error(fail.get(0));
            }
            return ApiResult.success(result.get("success"), "加入成功");
        } catch (IllegalArgumentException ex) {
            return ApiResult.error(ex.getMessage());
        }
    }

	// ====== 消息批量退出队列 ======
    @PostMapping("/queue/dequeue")
    public ApiResult<?> dequeue(@RequestBody java.util.Map<String, Object> payload) {
        Object queueIdObj = payload.get("queueId");
        if (queueIdObj == null) {
            return ApiResult.error("queueId 不能为空");
        }
        Long queueId;
        try {
            queueId = Long.valueOf(String.valueOf(queueIdObj));
        } catch (NumberFormatException e) {
            return ApiResult.error("queueId 非法");
        }

        Object idsObj = payload.get("messageIds");
        if (idsObj == null) {
            return ApiResult.error("messageIds 不能为空");
        }

        java.util.List<String> messageIds;
        if (idsObj instanceof java.util.Collection) {
            messageIds = new java.util.ArrayList<>();
            for (Object o : (java.util.Collection<?>) idsObj) {
                messageIds.add(String.valueOf(o));
            }
        } else if (idsObj instanceof String) {
            messageIds = java.util.Arrays.asList(String.valueOf(idsObj).split(","));
        } else {
            return ApiResult.error("messageIds 类型不支持");
        }

        java.util.Map<String, java.util.List<String>> result = messageEvaluationService.dequeueBatch(messageIds, queueId);
        java.util.List<String> fail = result.get("fail");
        if (fail != null && !fail.isEmpty()) {
            // 只要有一条失败立即返回首条失败信息
            return ApiResult.error(fail.get(0));
        }
        return ApiResult.success(result.get("success"), "退出成功");
    }

	// ====== 队列消息打分（编辑） ======
	@PutMapping("/queue/evaluation/{id}")
	public ApiResult<Boolean> score(@PathVariable Long id, @RequestBody Map<String, Object> payload, HttpServletRequest request) {
		// 1) 解析并校验 token，获取评估人
		String authHeader = request.getHeader("Authorization");
		String evaluator = null;
		if (authHeader != null && authHeader.startsWith("Bearer ")) {
			String token = authHeader.substring(7);
			Claims claims = jwtUtil.getClaimsFromToken(token);
			Object uid = claims.get("userId");
			if (uid != null) evaluator = String.valueOf(uid);
		}
		if (evaluator == null || evaluator.isEmpty()) {
			return ApiResult.error("未获取到用户信息");
		}

		// 2) 获取评价记录与队列维度数量
		var eval = messageEvaluationService.getById(id);
		if (eval == null) return ApiResult.error("记录不存在");
		var queue = evaluationQueueService.getById(eval.getQueueId());
		if (queue == null) return ApiResult.error("队列不存在");
		int expected = 0;
		if (queue.getDimensionIds() != null && !queue.getDimensionIds().isEmpty()) {
			expected = (int) java.util.Arrays.stream(queue.getDimensionIds().split(","))
					.filter(s -> s != null && !s.trim().isEmpty()).count();
		}

		// 3) 解析 scoreJson，必须是数组，长度与维度数一致；数组项为对象：{dimensionId: Long, score: Number}
		Object sj = payload.get("scoreJson");
		JsonNode node;
		try {
			if (sj == null) {
				return ApiResult.error("scoreJson 不能为空");
			} else if (sj instanceof String) {
				node = objectMapper.readTree((String) sj);
			} else {
				node = objectMapper.valueToTree(sj);
			}
		} catch (Exception e) {
			return ApiResult.error("scoreJson 不是有效的JSON");
		}
		if (node == null || !node.isArray()) {
			return ApiResult.error("scoreJson 必须为数组");
		}
		java.util.Set<Long> required = new java.util.LinkedHashSet<>();
		if (expected > 0) {
			for (String s : queue.getDimensionIds().split(",")) {
				if (s != null && !s.trim().isEmpty()) {
					try { required.add(Long.valueOf(s.trim())); } catch (NumberFormatException ignore) {}
				}
			}
		}
		if (node.size() != required.size()) {
			return ApiResult.error("scoreJson 数组长度应为 " + required.size() + ", 实际为 " + node.size());
		}
		java.util.Set<Long> seen = new java.util.HashSet<>();
		for (int i = 0; i < node.size(); i++) {
			JsonNode item = node.get(i);
			if (item == null || item.isNull() || !item.isObject()) {
				return ApiResult.error("scoreJson 第 " + (i + 1) + " 项必须为对象");
			}
			JsonNode dimNode = item.get("dimensionId");
			JsonNode scoreNode = item.get("score");
			if (dimNode == null || !dimNode.canConvertToLong()) {
				return ApiResult.error("第 " + (i + 1) + " 项缺少有效的 dimensionId");
			}
			long dimId = dimNode.asLong();
			if (!required.contains(dimId)) {
				return ApiResult.error("第 " + (i + 1) + " 项 dimensionId=" + dimId + " 不在该队列维度中");
			}
			if (seen.contains(dimId)) {
				return ApiResult.error("维度 " + dimId + " 出现重复评分");
			}
			seen.add(dimId);
			if (scoreNode == null || !scoreNode.isNumber()) {
				return ApiResult.error("第 " + (i + 1) + " 项缺少数值类型的 score");
			}
		}
		if (!seen.containsAll(required)) {
			return ApiResult.error("评分缺少部分队列维度");
		}
		String scoreJson;
		try { scoreJson = objectMapper.writeValueAsString(node); } catch (JsonProcessingException e) { return ApiResult.error("scoreJson 序列化失败"); }

		String contentFix = payload.get("contentFix") == null ? null : String.valueOf(payload.get("contentFix"));

		// 4) 固定评估状态为 1
		String err = messageEvaluationService.scoreAndUpdate(id, scoreJson, contentFix, 1, evaluator);
		return err == null ? ApiResult.success(true, "更新成功") : ApiResult.error(err);
	}

	// ====== 展示队列中的消息 ======
	@GetMapping("/queue/{queueId}/messages")
	public ApiResult<List<MessageEvaluationDto>> listQueueMessages(@PathVariable Long queueId,
																		 @RequestParam(required = false) Integer status) {
		return ApiResult.success(messageEvaluationService.listByQueue(queueId, status));
	}

	// ====== 评估统计接口 ======

	/**
	 * 评分统计 - 按维度和评估类型统计评分分布
	 */
	@GetMapping("/stats/score-statistics")
	public ApiResult<Map<String, Object>> getScoreStatistics(
			@RequestParam String start,
			@RequestParam String end,
			@RequestParam(required = false) String dimensionIds,
			@RequestParam(required = false) String evaluationType,
			@RequestParam(required = false) String modelIds) {
		try {
			LocalDateTime s = parseDateTimeStart(start);
			LocalDateTime e = parseDateTimeEndInclusive(end);
			List<Long> dimIds = parseDimensionIds(dimensionIds);
			List<String> mIds = parseModelIds(modelIds);
			
			// 获取评分统计
			List<Map<String, Object>> statistics = messageEvaluationService.getScoreStatistics(s, e, dimIds, evaluationType, mIds);
			
			// 获取评估数量统计
			Map<String, Object> counts = messageEvaluationService.getEvaluationCounts(s, e, evaluationType, mIds);
			
			Map<String, Object> result = new java.util.HashMap<>();
			result.put("statistics", statistics);
			result.put("counts", counts);
			
			return ApiResult.success(result);
		} catch (IllegalArgumentException ex) {
			return ApiResult.error(ex.getMessage());
		}
	}

	/**
	 * 评分区间分析 - 统计评分在不同区间的分布
	 */
	@GetMapping("/stats/score-range-distribution")
	public ApiResult<List<Map<String, Object>>> getScoreRangeDistribution(
			@RequestParam String start,
			@RequestParam String end,
			@RequestParam(required = false) String dimensionIds,
			@RequestParam(required = false) String evaluationType,
			@RequestParam(required = false) String modelIds) {
		try {
			LocalDateTime s = parseDateTimeStart(start);
			LocalDateTime e = parseDateTimeEndInclusive(end);
			List<Long> dimIds = parseDimensionIds(dimensionIds);
			List<String> mIds = parseModelIds(modelIds);
			
			List<Map<String, Object>> distribution = messageEvaluationService.getScoreRangeDistribution(s, e, dimIds, evaluationType, mIds);
			return ApiResult.success(distribution);
		} catch (IllegalArgumentException ex) {
			return ApiResult.error(ex.getMessage());
		}
	}

	/**
	 * 评分趋势 - 按时间展示评分变化趋势
	 */
	@GetMapping("/stats/score-trend")
	public ApiResult<List<Map<String, Object>>> getScoreTrend(
			@RequestParam String start,
			@RequestParam String end,
			@RequestParam(defaultValue = "month") String period,
			@RequestParam(required = false) String dimensionIds,
			@RequestParam(required = false) String evaluationType,
			@RequestParam(required = false) String modelIds) {
		try {
			LocalDateTime s = parseDateTimeStart(start);
			LocalDateTime e = parseDateTimeEndInclusive(end);
			List<Long> dimIds = parseDimensionIds(dimensionIds);
			List<String> mIds = parseModelIds(modelIds);
			
			List<Map<String, Object>> trend = messageEvaluationService.getScoreTrend(s, e, dimIds, period, evaluationType, mIds);
			return ApiResult.success(trend);
		} catch (IllegalArgumentException ex) {
			return ApiResult.error(ex.getMessage());
		}
	}

	// ====== 辅助方法 ======

	/**
	 * 解析开始时间
	 */
	private LocalDateTime parseDateTimeStart(String value) {
		if (value == null || value.isEmpty()) {
			throw new IllegalArgumentException("start/end 参数不能为空");
		}
		DateTimeFormatter[] fmts = new DateTimeFormatter[] {
				DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
				DateTimeFormatter.ISO_LOCAL_DATE_TIME
		};
		for (DateTimeFormatter f : fmts) {
			try {
				return LocalDateTime.parse(value, f);
			} catch (DateTimeParseException ignore) { }
		}
		try {
			LocalDate d = LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
			return d.atStartOfDay();
		} catch (DateTimeParseException e) {
			throw new IllegalArgumentException("时间格式错误，支持：yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd'T'HH:mm:ss 或 yyyy-MM-dd");
		}
	}

	/**
	 * 解析结束时间（包含当天）
	 */
	private LocalDateTime parseDateTimeEndInclusive(String value) {
		if (value == null || value.isEmpty()) {
			throw new IllegalArgumentException("start/end 参数不能为空");
		}
		DateTimeFormatter[] fmts = new DateTimeFormatter[] {
				DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
				DateTimeFormatter.ISO_LOCAL_DATE_TIME
		};
		for (DateTimeFormatter f : fmts) {
			try {
				return LocalDateTime.parse(value, f);
			} catch (DateTimeParseException ignore) { }
		}
		try {
			LocalDate d = LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
			return d.atTime(LocalTime.of(23, 59, 59));
		} catch (DateTimeParseException e) {
			throw new IllegalArgumentException("时间格式错误，支持：yyyy-MM-dd HH:mm:ss 或 yyyy-MM-dd'T'HH:mm:ss 或 yyyy-MM-dd");
		}
	}

	/**
	 * 解析维度ID列表
	 */
	private List<Long> parseDimensionIds(String dimensionIds) {
		if (dimensionIds == null || dimensionIds.trim().isEmpty()) {
			return null;
		}
		
		List<Long> result = new ArrayList<>();
		String[] ids = dimensionIds.split(",");
		for (String id : ids) {
			try {
				result.add(Long.valueOf(id.trim()));
			} catch (NumberFormatException e) {
				throw new IllegalArgumentException("维度ID格式错误: " + id);
			}
		}
		return result.isEmpty() ? null : result;
	}

	/**
	 * 解析模型ID列表
	 */
	private List<String> parseModelIds(String modelIds) {
		if (modelIds == null || modelIds.trim().isEmpty()) {
			return null;
		}
		
		List<String> result = new ArrayList<>();
		String[] ids = modelIds.split(",");
		for (String id : ids) {
			String trimmed = id.trim();
			if (!trimmed.isEmpty()) {
				result.add(trimmed);
			}
		}
		return result.isEmpty() ? null : result;
	}

	// ====== 测试接口 ======
	
	/**
	 * 测试查询原始评估数据
	 */
	@GetMapping("/test/raw-data")
	public ApiResult<List<Map<String, Object>>> testRawData(
			@RequestParam String start,
			@RequestParam String end) {
		try {
			LocalDateTime s = parseDateTimeStart(start);
			LocalDateTime e = parseDateTimeEndInclusive(end);
			
			// 直接查询原始数据用于调试
			return ApiResult.success(messageEvaluationService.getTestRawData(s, e));
		} catch (Exception ex) {
			return ApiResult.error(ex.getMessage());
		}
	}
}