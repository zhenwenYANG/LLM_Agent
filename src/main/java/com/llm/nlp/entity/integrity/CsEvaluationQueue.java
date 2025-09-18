package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CsEvaluationQueue {
	private Long id;
	private String name;
	private String description;
	private String dimensionIds; // 逗号分隔的维度ID
	private Integer type; // 0=人工, 1=模型
	private LocalDateTime createTime;
}