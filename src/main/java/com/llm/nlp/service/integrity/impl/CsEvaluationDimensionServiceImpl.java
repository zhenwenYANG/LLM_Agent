package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.entity.integrity.CsEvaluationDimension;
import com.llm.nlp.mapper.integrity.CsEvaluationDimensionMapper;
import com.llm.nlp.service.integrity.CsEvaluationDimensionService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CsEvaluationDimensionServiceImpl implements CsEvaluationDimensionService {

	@Resource
	private CsEvaluationDimensionMapper evaluationDimensionMapper;

	@Override
	@Transactional
	public String add(CsEvaluationDimension record) {
		if (record == null || record.getName() == null || record.getName().isEmpty()) {
			return "维度名称不能为空";
		}
		int exists = evaluationDimensionMapper.countByName(record.getName());
		if (exists > 0) {
			return "维度名称已存在";
		}
		record.setCreateTime(LocalDateTime.now());
		evaluationDimensionMapper.insert(record);
		return null;
	}

	@Override
	@Transactional
	public String update(CsEvaluationDimension record) {
		if (record == null || record.getId() == null) {
			return "ID不能为空";
		}
		if (record.getName() == null || record.getName().isEmpty()) {
			return "维度名称不能为空";
		}
		int exists = evaluationDimensionMapper.countByNameExcludeId(record.getName(), record.getId());
		if (exists > 0) {
			return "维度名称已存在";
		}
		evaluationDimensionMapper.update(record);
		return null;
	}

	@Override
	@Transactional
	public String delete(Long id) {
		if (id == null) {
			return "ID不能为空";
		}
		evaluationDimensionMapper.deleteById(id);
		return null;
	}

	@Override
	public CsEvaluationDimension getById(Long id) {
		return evaluationDimensionMapper.selectById(id);
	}

	@Override
	public List<CsEvaluationDimension> listAll(String name) {
		return evaluationDimensionMapper.selectAll(name);
	}
}


