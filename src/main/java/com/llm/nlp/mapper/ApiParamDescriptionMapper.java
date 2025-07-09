package com.llm.nlp.mapper;

import com.llm.nlp.entity.ApiParamDescription;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface ApiParamDescriptionMapper {
    
    int insert(ApiParamDescription apiParamDescription);
    
    int updateById(ApiParamDescription apiParamDescription);
    
    int deleteById(Long id);
    
    int deleteByApiId(Long apiId);
    
    ApiParamDescription selectById(Long id);
    
    List<ApiParamDescription> selectByApiId(Long apiId);
    
    List<ApiParamDescription> selectAll();
} 