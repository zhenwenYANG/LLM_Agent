package com.llm.nlp.service.integrity;

import com.llm.nlp.entity.integrity.CsEvaluationDimension;

import java.util.List;

public interface CsEvaluationDimensionService {

	String add(CsEvaluationDimension record);

	String update(CsEvaluationDimension record);

	String delete(Long id);

	CsEvaluationDimension getById(Long id);

	List<CsEvaluationDimension> listAll(String name);
}


