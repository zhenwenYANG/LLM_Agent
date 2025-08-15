package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.EvaluationQueueDto;
import com.llm.nlp.entity.integrity.CsEvaluationQueue;

import java.util.List;

public interface CsEvaluationQueueService {

	String add(CsEvaluationQueue record);

	String update(CsEvaluationQueue record);

	String delete(Long id);

	CsEvaluationQueue getById(Long id);

	List<EvaluationQueueDto> listAll(String name);

	EvaluationQueueDto getDetail(Long id);
}


