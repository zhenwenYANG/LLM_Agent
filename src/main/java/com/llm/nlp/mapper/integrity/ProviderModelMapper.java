package com.llm.nlp.mapper.integrity;

import com.llm.nlp.dto.integrity.LocalOpenaiModelDto;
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

    /**
     * 根据主键查询模型信息
     * @param id 主键ID
     * @return ProviderModel
     */
    ProviderModel selectById(Long id);

    // 保留旧方法，供其他功能使用
    List<com.llm.nlp.dto.integrity.ModelDto> queryModelList();

    int update(ProviderModel providerModel);

    int deleteByProviderId(Long providerId);

    /**
     * 查询 type=openai 的模型列表（cs_provider_model JOIN cs_provider）
     */
    List<LocalOpenaiModelDto> selectOpenaiModels();
} 