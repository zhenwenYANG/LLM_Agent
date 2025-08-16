package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CsChatMessageFeedback {
	private Long id;
	private String chatId;
	private String msgId;
	private String userId;
	/** 0=赞, 1=踩 */
	private Integer type;
	private LocalDateTime createTime;
}




