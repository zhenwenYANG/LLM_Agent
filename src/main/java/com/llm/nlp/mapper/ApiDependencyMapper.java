package com.llm.nlp.mapper;

import com.llm.nlp.entity.ApiDependency;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ApiDependencyMapper {
    int insertBatch(@Param("list") List<ApiDependency> list);

    int deleteByApiId(Long apiId);

    List<ApiDependency> selectByApiId(Long apiId);
}
