package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.entity.integrity.CsChatMessageLog;
import com.llm.nlp.service.integrity.CsChatMessageLogService;
import com.llm.nlp.service.integrity.CsChatMessageFeedbackService;
import com.llm.nlp.entity.integrity.CsChatMessageFeedback;
import com.llm.nlp.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.LinkedHashMap;

@RestController
@RequestMapping("/api/integrity/chat-log")
public class CsChatMessageLogController {

	@Resource
	private CsChatMessageLogService logService;

	@Resource
	private JwtUtil jwtUtil;

	@Resource
	private CsChatMessageFeedbackService feedbackService;

	@PostMapping
	public ApiResult<Boolean> add(@RequestBody CsChatMessageLog log, HttpServletRequest request) {
		String authHeader = request.getHeader("Authorization");
		if (authHeader != null && authHeader.startsWith("Bearer ")) {
			String token = authHeader.substring(7);
			Claims claims = jwtUtil.getClaimsFromToken(token);
			Object uid = claims.get("userId");
			if (uid != null) {
				log.setUserId(String.valueOf(uid));
			}
		}
		return ApiResult.success(logService.add(log));
	}

	// 不分页列表：根据用户token解析的 userId、时间范围、主题过滤
	@GetMapping("/list")
	public ApiResult<List<CsChatMessageLog>> list(
			@RequestParam(required = false, name = "chatTopic") String chatTopic,
			@RequestParam String startTime,
			@RequestParam String endTime,
			HttpServletRequest request) {
		try {
			LocalDateTime s = parseDateTimeStart(startTime);
			LocalDateTime e = parseDateTimeEndInclusive(endTime);
			String uidStr = null;
			String authHeader = request.getHeader("Authorization");
			if (authHeader != null && authHeader.startsWith("Bearer ")) {
				String token = authHeader.substring(7);
				Claims claims = jwtUtil.getClaimsFromToken(token);
				Object uid = claims.get("userId");
				if (uid != null) uidStr = String.valueOf(uid);
			}
			if (uidStr == null || uidStr.isEmpty()) {
				return ApiResult.error("未获取到用户信息");
			}
			List<CsChatMessageLog> list = logService.listByUserAndFilter(chatTopic, s, e, uidStr);
			return ApiResult.success(list);
		} catch (IllegalArgumentException ex) {
			return ApiResult.error(ex.getMessage());
		}
	}

    @GetMapping("/stats/conversations/period")
    public ApiResult<List<Map<String, Object>>> conversationsByPeriod(
            @RequestParam(required = false, name = "models") String models,
            @RequestParam(defaultValue = "month") String period,
            @RequestParam String start,
            @RequestParam String end) {
        try {
            LocalDateTime s = parseDateTimeStart(start);
            LocalDateTime e = parseDateTimeEndInclusive(end);
            String fmt = resolveFmt(period);
            List<Map<String, Object>> rows = logService.countConversationsByPeriod(mergeModelIds(null, models), s, e, fmt);
            Map<String, Number> zeros = new LinkedHashMap<>();
            zeros.put("conversationCount", 0);
            List<Map<String, Object>> filled = fillPeriods(rows, s, e, period, "period", zeros);
            return ApiResult.success(filled);
        } catch (IllegalArgumentException ex) {
            return ApiResult.error(ex.getMessage());
        }
    }

	@PostMapping("/feedback")
	public ApiResult<Boolean> feedback(@RequestBody Map<String, Object> payload, HttpServletRequest request) {
		Object chatId = payload.get("chatId");
		Object msgId = payload.get("msgId");
		Object type = payload.get("type");
		if (msgId == null || String.valueOf(msgId).isEmpty()) {
			return ApiResult.error("msgId 不能为空");
		}
		if (type == null) {
			return ApiResult.error("type 不能为空 (0=赞,1=踩,2=取消)");
		}
		int t;
		try {
			t = Integer.parseInt(String.valueOf(type));
		} catch (NumberFormatException e) {
			return ApiResult.error("type 必须为数字 0 或 1");
		}
		if (t != 0 && t != 1 && t != 2) {
			return ApiResult.error("type 仅支持 0/1/2");
		}
		CsChatMessageFeedback fb = new CsChatMessageFeedback();
		fb.setChatId(chatId == null ? null : String.valueOf(chatId));
		fb.setMsgId(String.valueOf(msgId));
		fb.setType(t);
		// 从 JWT 取 userId
		String authHeader = request.getHeader("Authorization");
		if (authHeader != null && authHeader.startsWith("Bearer ")) {
			String token = authHeader.substring(7);
			Claims claims = jwtUtil.getClaimsFromToken(token);
			Object uid = claims.get("userId");
			if (uid != null) {
				fb.setUserId(String.valueOf(uid));
			}
		}
		if (fb.getUserId() == null || fb.getUserId().isEmpty()) {
			return ApiResult.error("未获取到用户信息");
		}
		if (t == 2) {
			// 取消：删除用户对该消息的反馈
			return ApiResult.success(feedbackService.deleteByMsgIdAndUserId(fb.getMsgId(), fb.getUserId()));
		} else {
			// 赞或踩：若已存在则禁止重复
			int exists = feedbackService.countByMsgIdAndUserId(fb.getMsgId(), fb.getUserId());
			if (exists > 0) {
				return ApiResult.error("已评价，不能重复操作！");
			}
			return ApiResult.success(feedbackService.save(fb));
		}
	}

    @GetMapping("/stats/messages/by-chat-topic")
    public ApiResult<List<Map<String, Object>>> messagesByChatTopic(
            @RequestParam(required = false, name = "models") String models,
            @RequestParam String start,
            @RequestParam String end) {
        try {
            LocalDateTime s = parseDateTimeStart(start);
            LocalDateTime e = parseDateTimeEndInclusive(end);
            return ApiResult.success(logService.countMessagesByChatTopic(mergeModelIds(null, models), s, e));
        } catch (IllegalArgumentException ex) {
            return ApiResult.error(ex.getMessage());
        }
    }

    @GetMapping("/stats/messages/period")
    public ApiResult<List<Map<String, Object>>> messagesByPeriod(
            @RequestParam(required = false, name = "models") String models,
            @RequestParam(defaultValue = "month") String period,
            @RequestParam String start,
            @RequestParam String end) {
        try {
            LocalDateTime s = parseDateTimeStart(start);
            LocalDateTime e = parseDateTimeEndInclusive(end);
            String fmt = resolveFmt(period);
            List<Map<String, Object>> rows = logService.countMessagesByPeriod(mergeModelIds(null, models), s, e, fmt);
            Map<String, Number> zeros = new LinkedHashMap<>();
            zeros.put("messageCount", 0);
            List<Map<String, Object>> filled = fillPeriods(rows, s, e, period, "period", zeros);
            return ApiResult.success(filled);
        } catch (IllegalArgumentException ex) {
            return ApiResult.error(ex.getMessage());
        }
    }

    @GetMapping("/stats/tokens/by-model")
    public ApiResult<List<Map<String, Object>>> tokensByModelOrAgent(
            @RequestParam(required = false, name = "models") String models,
            @RequestParam String start,
            @RequestParam String end) {
        try {
            LocalDateTime s = parseDateTimeStart(start);
            LocalDateTime e = parseDateTimeEndInclusive(end);
            return ApiResult.success(logService.sumTokensByModelOrAgent(mergeModelIds(null, models), s, e));
        } catch (IllegalArgumentException ex) {
            return ApiResult.error(ex.getMessage());
        }
    }

    @GetMapping("/stats/tokens/by-date")
    public ApiResult<List<Map<String, Object>>> tokensByDate(
            @RequestParam(required = false, name = "models") String models,
            @RequestParam String start,
            @RequestParam String end) {
        try {
            LocalDateTime s = parseDateTimeStart(start);
            LocalDateTime e = parseDateTimeEndInclusive(end);
            List<Map<String, Object>> rows = logService.sumTokensByDate(mergeModelIds(null, models), s, e);
            Map<String, Number> zeros = new LinkedHashMap<>();
            zeros.put("inputTokenTotal", 0);
            zeros.put("outputTokenTotal", 0);
            zeros.put("tokenTotal", 0);
            List<Map<String, Object>> filled = fillPeriods(rows, s, e, "day", "day", zeros);
            return ApiResult.success(filled);
        } catch (IllegalArgumentException ex) {
            return ApiResult.error(ex.getMessage());
        }
    }

    @GetMapping("/stats/messages/by-user")
    public ApiResult<List<Map<String, Object>>> messagesByUser(
            @RequestParam(required = false, name = "models") String models,
            @RequestParam String start,
            @RequestParam String end) {
        try {
            LocalDateTime s = parseDateTimeStart(start);
            LocalDateTime e = parseDateTimeEndInclusive(end);
            return ApiResult.success(logService.countMessagesByUser(mergeModelIds(null, models), s, e));
        } catch (IllegalArgumentException ex) {
            return ApiResult.error(ex.getMessage());
        }
    }

    // 新增：按用户统计 输入、输出、总token
    @GetMapping("/stats/tokens/by-user")
    public ApiResult<List<Map<String, Object>>> tokensByUser(
            @RequestParam(required = false, name = "models") String models,
            @RequestParam String start,
            @RequestParam String end) {
        try {
            LocalDateTime s = parseDateTimeStart(start);
            LocalDateTime e = parseDateTimeEndInclusive(end);
            return ApiResult.success(logService.sumTokensByUser(mergeModelIds(null, models), s, e));
        } catch (IllegalArgumentException ex) {
            return ApiResult.error(ex.getMessage());
        }
    }

    // 新增：点赞/踩 趋势（按月/天）
    @GetMapping("/stats/feedback/period")
    public ApiResult<List<Map<String, Object>>> feedbackTrendByPeriod(
            @RequestParam(required = false, name = "models") String models,
            @RequestParam(defaultValue = "month") String period,
            @RequestParam String start,
            @RequestParam String end) {
        try {
            LocalDateTime s = parseDateTimeStart(start);
            LocalDateTime e = parseDateTimeEndInclusive(end);
            String fmt = resolveFmt(period);
            List<Map<String, Object>> rows = logService.feedbackTrendByPeriod(mergeModelIds(null, models), s, e, fmt);
            Map<String, Number> zeros = new LinkedHashMap<>();
            zeros.put("likeCount", 0);
            zeros.put("dislikeCount", 0);
            List<Map<String, Object>> filled = fillPeriods(rows, s, e, period, "period", zeros);
            return ApiResult.success(filled);
        } catch (IllegalArgumentException ex) {
            return ApiResult.error(ex.getMessage());
        }
    }

    // 平均输出效率（token_rate）趋势
    @GetMapping("/stats/efficiency/period")
    public ApiResult<List<Map<String, Object>>> efficiencyByPeriod(
            @RequestParam(required = false, name = "models") String models,
            @RequestParam(defaultValue = "month") String period,
            @RequestParam String start,
            @RequestParam String end) {
        try {
            LocalDateTime s = parseDateTimeStart(start);
            LocalDateTime e = parseDateTimeEndInclusive(end);
            String fmt = resolveFmt(period);
            List<Map<String, Object>> rows = logService.avgTokenRateByPeriod(mergeModelIds(null, models), s, e, fmt);
            Map<String, Number> zeros = new LinkedHashMap<>();
            zeros.put("avgTokenRate", 0);
            List<Map<String, Object>> filled = fillPeriods(rows, s, e, period, "period", zeros);
            return ApiResult.success(filled);
        } catch (IllegalArgumentException ex) {
            return ApiResult.error(ex.getMessage());
        }
    }

    // 各模型首字时延分位统计
    @GetMapping("/stats/delay/percentile-by-model")
    public ApiResult<List<Map<String, Object>>> delayPercentileByModel(
            @RequestParam(required = false, name = "models") String models,
            @RequestParam String start,
            @RequestParam String end) {
        try {
            LocalDateTime s = parseDateTimeStart(start);
            LocalDateTime e = parseDateTimeEndInclusive(end);
            return ApiResult.success(logService.percentileDelayByModel(mergeModelIds(null, models), s, e));
        } catch (IllegalArgumentException ex) {
            return ApiResult.error(ex.getMessage());
        }
    }

    // 首字时延分位趋势（按月/天）
    @GetMapping("/stats/delay/percentile-period")
    public ApiResult<List<Map<String, Object>>> delayPercentileTrendByPeriod(
            @RequestParam(required = false, name = "models") String models,
            @RequestParam(defaultValue = "month") String period,
            @RequestParam String start,
            @RequestParam String end) {
        try {
            LocalDateTime s = parseDateTimeStart(start);
            LocalDateTime e = parseDateTimeEndInclusive(end);
            String fmt = resolveFmt(period);
            List<Map<String, Object>> rows = logService.percentileDelayTrendByPeriod(mergeModelIds(null, models), s, e, fmt);
            Map<String, Number> zeros = new LinkedHashMap<>();
            zeros.put("p50", 0);
            zeros.put("p90", 0);
            zeros.put("p95", 0);
            zeros.put("p99", 0);
            List<Map<String, Object>> filled = fillPeriods(rows, s, e, period, "period", zeros);
            return ApiResult.success(filled);
        } catch (IllegalArgumentException ex) {
            return ApiResult.error(ex.getMessage());
        }
    }

    @GetMapping("/page")
    public ApiResult<Map<String, Object>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false, name = "chatTopic") String chatTopic,
            @RequestParam(required = false, name = "chatId") String chatId,
            @RequestParam(required = false, name = "userId") String userId,
            @RequestParam(required = false, name = "start") String start,
            @RequestParam(required = false, name = "end") String end,
            @RequestParam(required = false, name = "sortBy1") String sortBy1,
            @RequestParam(required = false, name = "sortBy2") String sortBy2) {
        try {
            LocalDateTime s = start == null || start.isEmpty() ? null : parseDateTimeStart(start);
            LocalDateTime e = end == null || end.isEmpty() ? null : parseDateTimeEndInclusive(end);
            
            // 验证排序字段
            String validatedSortBy1 = validateSortField(sortBy1);
            String validatedSortBy2 = validateSortField(sortBy2);
            
            // 校验两个排序字段不能相同
            if (validatedSortBy1 != null && validatedSortBy2 != null && 
                validatedSortBy1.equals(validatedSortBy2)) {
                return ApiResult.error("排序字段不能重复，请选择不同的排序字段");
            }
            
            List<CsChatMessageLog> list = logService.page(chatTopic, chatId, s, e, userId, page, size, validatedSortBy1, validatedSortBy2);
            int total = logService.count(chatTopic, chatId, s, e, userId);
            Map<String, Object> result = new HashMap<>();
            result.put("list", list);
            result.put("total", total);
            result.put("page", page);
            result.put("size", size);
            return ApiResult.success(result);
        } catch (IllegalArgumentException ex) {
            return ApiResult.error(ex.getMessage());
        }
    }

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

    private List<Map<String, Object>> fillPeriods(List<Map<String, Object>> rows,
                                                  LocalDateTime start,
                                                  LocalDateTime end,
                                                  String periodType,
                                                  String periodKey,
                                                  Map<String, Number> zeroFields) {
        String p = periodType == null ? "month" : periodType.trim().toLowerCase();
        List<String> labels = new ArrayList<>();
        if ("day".equals(p)) {
            LocalDate d = start.toLocalDate();
            LocalDate last = end.toLocalDate();
            while (!d.isAfter(last)) {
                labels.add(d.format(DateTimeFormatter.ISO_LOCAL_DATE));
                d = d.plusDays(1);
            }
        } else if ("month".equals(p)) {
            YearMonth m = YearMonth.from(start);
            YearMonth last = YearMonth.from(end);
            while (!m.isAfter(last)) {
                labels.add(m.toString()); // default ISO format yyyy-MM
                m = m.plusMonths(1);
            }
        } else {
            throw new IllegalArgumentException("period 仅支持 month 或 day");
        }

        Map<String, Map<String, Object>> byLabel = new LinkedHashMap<>();
        if (rows != null) {
            for (Map<String, Object> r : rows) {
                Object keyVal = r.get(periodKey);
                if (keyVal != null) {
                    byLabel.put(String.valueOf(keyVal), r);
                }
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (String label : labels) {
            Map<String, Object> r = byLabel.get(label);
            if (r == null) {
                r = new LinkedHashMap<>();
                r.put(periodKey, label);
                for (Map.Entry<String, Number> e : zeroFields.entrySet()) {
                    r.put(e.getKey(), e.getValue());
                }
            }
            result.add(r);
        }
        return result;
    }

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

    private List<String> mergeModelIds(List<String> modelIds, String models) {
        java.util.LinkedHashSet<String> set = new java.util.LinkedHashSet<>();
        if (modelIds != null) {
            for (String m : modelIds) {
                if (m != null && !m.isEmpty()) set.add(m.trim());
            }
        }
        if (models != null && !models.isEmpty()) {
            String cleaned = models.trim();
            // 支持以逗号、分号、空白分隔；也支持 JSON 数组如 ["a","b"]
            if (cleaned.startsWith("[") && cleaned.endsWith("]")) {
                cleaned = cleaned.substring(1, cleaned.length()-1);
            }
            // 仅逗号分割，允许逗号两侧有空格
            String[] parts = cleaned.split("\\s*,\\s*");
            for (String p : parts) {
                String v = p.replaceAll("^\"|\"$", "").trim();
                if (!v.isEmpty()) set.add(v);
            }
        }
        return set.isEmpty() ? null : new java.util.ArrayList<>(set);
    }

    /**
     * 验证排序字段，返回有效的数据库字段名
     * 支持的排序字段：userId, agentId, modelId, chatTopic
     */
    private String validateSortField(String sortField) {
        if (sortField == null || sortField.trim().isEmpty()) {
            return null;
        }
        
        String field = sortField.trim().toLowerCase();
        switch (field) {
            case "userId":
                return "user_id";
            case "agentId":
            case "agent_id":
                return "agent_id";
            case "modelId":
                return "model_id";
            case "chatTopic":
                return "chat_topic";
            default:
                return null; // 无效字段返回null，会使用默认时间排序
        }
    }
}


