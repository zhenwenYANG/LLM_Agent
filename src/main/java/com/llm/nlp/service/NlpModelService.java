package com.llm.nlp.service;

import com.llm.nlp.entity.NlpModel;
import java.util.List;

public interface NlpModelService {
    List<NlpModel> getAllModels();
    
    NlpModel getModelById(Integer id);
    
    List<NlpModel> getModelsByGroup(String group);
    
    NlpModel getModelByModelId(String modelId);
} 