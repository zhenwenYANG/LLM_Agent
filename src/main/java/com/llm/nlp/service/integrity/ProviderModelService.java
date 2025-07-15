package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.ModelDto;
import com.llm.nlp.dto.integrity.ProviderModelDto;

import java.util.Map;
import java.util.List;

public interface ProviderModelService {
    Map<String, List<String>> getProviderModels(Long providerId);
    
    boolean addProviderModel(ProviderModelDto providerModelDto);
    
    boolean deleteProviderModel(Long id);

    List<ModelDto> getModelList();
}