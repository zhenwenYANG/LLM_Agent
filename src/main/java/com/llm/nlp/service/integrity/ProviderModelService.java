package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.ProviderModelDto;
import com.llm.nlp.entity.integrity.ProviderModel;

import java.util.Map;
import java.util.List;

public interface ProviderModelService {
    List<ProviderModel> getProviderModels(Long providerId);
    
    boolean addProviderModel(ProviderModelDto providerModelDto);
    
    boolean deleteProviderModel(Long id);

    /**
     * 获取所有服务商模型信息列表
     *
     * @return 服务商模型列表
     */
    List<ProviderModel> getModelList();

    boolean updateProviderModel(ProviderModelDto providerModelDto);
}