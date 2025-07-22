package com.llm.nlp.mapper;

import com.llm.nlp.entity.ApiInfo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface ApiInfoMapper {
    
    int insert(ApiInfo apiInfo);
    
    int updateById(ApiInfo apiInfo);
    
    int deleteById(Long id);
    
    ApiInfo selectById(Long id);
    
    ApiInfo selectByRequestUrl(String requestUrl,String user);
    
    // 查询所有API，支持可选的用户过滤
    List<ApiInfo> selectAll(@Param("user") String user);
    
    // 分页查询API，支持可选的用户过滤
    List<ApiInfo> selectByPage(@Param("offset") int offset, @Param("limit") int limit, @Param("user") String user);
    
    // 统计API数量，支持可选的用户过滤
    int count(@Param("user") String user);
} 