package com.llm.nlp.mapper.integrity;

import com.llm.nlp.dto.integrity.EvaluationQueueDto;
import com.llm.nlp.entity.integrity.CsEvaluationQueue;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CsEvaluationQueueMapper {

	int insert(CsEvaluationQueue record);

	int update(CsEvaluationQueue record);

	int deleteById(@Param("id") Long id);

	CsEvaluationQueue selectById(@Param("id") Long id);

	EvaluationQueueDto selectDtoById(@Param("id") Long id);

	List<EvaluationQueueDto> selectAllWithDimensions(@Param("name") String name, @Param("type") Integer type);

	// 分页查询与统计
	List<EvaluationQueueDto> selectPage(@Param("name") String name,
										@Param("type") Integer type,
	                                   @Param("offset") int offset,
	                                   @Param("limit") int limit);

	int countByName(@Param("name") String name, @Param("type") Integer type);
}