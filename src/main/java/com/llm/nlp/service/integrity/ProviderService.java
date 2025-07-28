package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.ProviderDto;
import com.llm.nlp.entity.integrity.Provider;

import java.util.List;
import java.util.Map;

public interface ProviderService {
    List<Provider> getAllProviders(String name);
    
    Provider getProviderById(Long id);
    
    boolean addProvider(ProviderDto providerDto);
    
    boolean updateProvider(ProviderDto providerDto);
    
    Map<String, Object> deleteProvider(Long id);
} 