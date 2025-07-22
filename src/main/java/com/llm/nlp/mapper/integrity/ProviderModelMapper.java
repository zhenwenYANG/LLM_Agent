package com.llm.nlp.mapper.integrity;

import com.llm.nlp.dto.integrity.ModelDto;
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

    List<ModelDto> queryModelList();

    int update(ProviderModel providerModel);
} 