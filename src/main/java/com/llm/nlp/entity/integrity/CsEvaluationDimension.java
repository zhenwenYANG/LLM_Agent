package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class CsEvaluationDimension {
	private Long id;
	private String name;
	private LocalDateTime createTime;
}


