package com.llm.nlp.mapper;

import com.llm.nlp.entity.ApiFieldDescription;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface ApiFieldDescriptionMapper {
    
    int insert(ApiFieldDescription apiFieldDescription);
    
    int updateById(ApiFieldDescription apiFieldDescription);
    
    int deleteById(Long id);
    
    int deleteByApiId(Long apiId);
    
    ApiFieldDescription selectById(Long id);
    
    List<ApiFieldDescription> selectByApiId(Long apiId);
    
    List<ApiFieldDescription> selectAll();
} 