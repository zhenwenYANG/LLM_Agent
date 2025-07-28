package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.ProviderModelDto;
import com.llm.nlp.entity.integrity.ProviderModel;
import com.llm.nlp.mapper.integrity.CsAgentModelConfigMapper;
import com.llm.nlp.mapper.integrity.CsKnowledgeBaseMapper;
import com.llm.nlp.mapper.integrity.ProviderModelMapper;
import com.llm.nlp.service.integrity.ProviderModelService;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProviderModelServiceImpl implements ProviderModelService {

    @Resource
    private ProviderModelMapper providerModelMapper;
    
    @Resource
    private CsAgentModelConfigMapper csAgentModelConfigMapper;
    
    @Resource
    private CsKnowledgeBaseMapper csKnowledgeBaseMapper;


    @Override
    public List<ProviderModel> getProviderModels(Long providerId) {
        if (providerId == null) {
            return new ArrayList<>();
        }

        List<ProviderModel> models = providerModelMapper.selectByProviderId(providerId);

        return models;
    }

    @Override
    @Transactional
    public boolean addProviderModel(ProviderModelDto providerModelDto) {
        String modelId = providerModelDto.getModelId();
        if (providerModelDto == null || providerModelDto.getProviderId() == null || !StringUtils.hasText(modelId)) {
            throw new RuntimeException("服务商ID和模型ID不能为空");
        }
        // 校验同一服务商下 model_id 是否已存在
        if (providerModelMapper.checkModelIdExists(providerModelDto.getProviderId(), modelId) > 0) {
            throw new RuntimeException("该服务商下已存在此模型");
        }
        ProviderModel providerModel = new ProviderModel();
        BeanUtils.copyProperties(providerModelDto, providerModel);
        providerModel.setCreateTime(LocalDateTime.now());

        return providerModelMapper.insert(providerModel) > 0;
    }

    @Override
    @Transactional
    public boolean updateProviderModel(ProviderModelDto providerModelDto) {
        if (providerModelDto == null || providerModelDto.getId() == null) {
            return false;
        }
        ProviderModel providerModel = new ProviderModel();
        BeanUtils.copyProperties(providerModelDto, providerModel);
        return providerModelMapper.update(providerModel) > 0;
    }

    @Override
    @Transactional
    public boolean deleteProviderModel(Long id) {
        if (id == null) {
            return false;
        }
        return providerModelMapper.deleteById(id) > 0;
    }

    @Override
    public List<ProviderModel> getModelList() {
        return providerModelMapper.selectAll();
    }
    
    @Override
    public List<String> checkModelBindings(Long providerId) {
        List<String> boundModelNames = new ArrayList<>();
        
        // 获取该服务商下所有模型
        List<ProviderModel> models = providerModelMapper.selectByProviderId(providerId);
        
        for (ProviderModel model : models) {
            // 检查智能体绑定
            int agentBindCount = csAgentModelConfigMapper.countByModelId(model.getId());
            // 检查知识库绑定
            int knowledgeBindCount = csKnowledgeBaseMapper.countByModelId(model.getId());
            
            // 如果有任何绑定，就添加模型名到列表
            if (agentBindCount > 0 || knowledgeBindCount > 0) {
                boundModelNames.add(model.getModelName());
            }
        }
        
        return boundModelNames;
    }
    
    @Override
    @Transactional
    public boolean deleteByProviderId(Long providerId) {
        if (providerId == null) {
            return false;
        }
        return providerModelMapper.deleteByProviderId(providerId) > 0;
    }
} 