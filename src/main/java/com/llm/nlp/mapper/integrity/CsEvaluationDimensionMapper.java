package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsEvaluationDimension;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CsEvaluationDimensionMapper {

	int insert(CsEvaluationDimension record);

	int update(CsEvaluationDimension record);

	int deleteById(@Param("id") Long id);

	CsEvaluationDimension selectById(@Param("id") Long id);

	List<CsEvaluationDimension> selectAll(@Param("name") String name);

	int countByName(@Param("name") String name);

	int countByNameExcludeId(@Param("name") String name, @Param("id") Long id);
}


