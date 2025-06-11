package com.llm.nlp.mapper;

import com.llm.nlp.entity.NlpModel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NlpModelMapper {
    List<NlpModel> selectAll();
    
    NlpModel selectById(@Param("id") Integer id);
    
    List<NlpModel> selectByGroup(@Param("group") String group);
    
    NlpModel selectByModelId(@Param("modelId") String modelId);
} 