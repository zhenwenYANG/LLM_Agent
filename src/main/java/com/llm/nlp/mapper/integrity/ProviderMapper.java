package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.Provider;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProviderMapper {
    List<Provider> selectAll(@Param("name") String name);
    
    Provider selectById(Long id);
    
    Integer checkNameExists(@Param("name") String name, @Param("id") Long id);
    
    int insert(Provider provider);
    
    int update(Provider provider);
    
    int deleteById(Long id);
} 