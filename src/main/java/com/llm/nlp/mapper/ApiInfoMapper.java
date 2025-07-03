package com.llm.nlp.mapper;

import com.llm.nlp.entity.ApiInfo;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface ApiInfoMapper {
    
    int insert(ApiInfo apiInfo);
    
    int updateById(ApiInfo apiInfo);
    
    int deleteById(Long id);
    
    ApiInfo selectById(Long id);
    
    ApiInfo selectByRequestUrl(String requestUrl);
    
    List<ApiInfo> selectAll();
    
    List<ApiInfo> selectByPage(int offset, int limit);
    
    int count();
} 