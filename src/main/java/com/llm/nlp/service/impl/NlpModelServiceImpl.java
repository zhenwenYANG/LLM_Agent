package com.llm.nlp.service.impl;

import com.llm.nlp.entity.NlpModel;
import com.llm.nlp.mapper.NlpModelMapper;
import com.llm.nlp.service.NlpModelService;
import com.llm.nlp.util.AESUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class NlpModelServiceImpl implements NlpModelService {
    
    @Autowired
    private NlpModelMapper nlpModelMapper;

    @Override
    public List<NlpModel> getAllModels() {
        List<NlpModel> models = nlpModelMapper.selectAll();
        return models.stream()
                .peek(model -> model.setApiKey(AESUtil.encrypt(model.getApiKey())))
                .collect(Collectors.toList());
    }

    @Override
    public NlpModel getModelById(Integer id) {
        NlpModel model = nlpModelMapper.selectById(id);
        if (model != null) {
            model.setApiKey(AESUtil.encrypt(model.getApiKey()));
        }
        return model;
    }

    @Override
    public List<NlpModel> getModelsByGroup(String group) {
        List<NlpModel> models = nlpModelMapper.selectByGroup(group);
        return models.stream()
                .peek(model -> model.setApiKey(AESUtil.encrypt(model.getApiKey())))
                .collect(Collectors.toList());
    }

    @Override
    public NlpModel getModelByModelId(String modelId) {
        NlpModel model = nlpModelMapper.selectByModelId(modelId);
        if (model != null) {
            model.setApiKey(AESUtil.encrypt(model.getApiKey()));
        }
        return model;
    }
} 