package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.ProviderModel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProviderModelMapper {
    List<ProviderModel> selectByProviderId(@Param("providerId") Long providerId);
    
    int insert(ProviderModel providerModel);
    
    int deleteById(Long id);
    
    Integer checkModelIdExists(@Param("providerId") Long providerId, @Param("modelId") String modelId);

    List<ProviderModel> selectAll();

    // 保留旧方法，供其他功能使用
    List<com.llm.nlp.dto.integrity.ModelDto> queryModelList();

    int update(ProviderModel providerModel);

    int deleteByProviderId(Long providerId);
} 