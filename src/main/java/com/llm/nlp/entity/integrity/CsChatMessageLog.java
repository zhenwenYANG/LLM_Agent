package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CsChatMessageLog {
	private Long id;                    // 自增主键
	private String userId;              // 用户
	private String modelId;             // 使用的模型
	private String inputMsg;            // 用户输入
	private String outputMsg;           // 模型回复
	private String chatId;              // 会话ID(uuid)
	private Integer inputToken;         // 输入token
	private Integer outputToken;        // 输出token
	private Integer firstCharacterDelay;// 首字时延(ms)
	private BigDecimal tokenRate;       // token传送速率(token/s)
	private String msgId;               // 消息ID(uuid)
	private Integer status;             // 状态：0成功 1失败
	private String errorMsg;            // 失败时的错误信息
	private String chatTopic;           // 会话主题名称
	private String agentId;             // 智能体id
	private BigDecimal replyDurationSeconds; // 回复耗时(s)=输出token/token传送速率
	private String systemInstractions;  // 系统指令
	private String properties;          // 属性
	// 当前用户对该消息的反馈：0=赞,1=踩；无记录则为 null（非表字段）
	private Integer feedbackType;
	// 用户名称（关联cs_user表，非表字段）
	private String userName;
	private LocalDateTime createTime;   // 创建时间
}


