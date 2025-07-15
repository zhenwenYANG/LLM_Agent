package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.ModelDto;
import com.llm.nlp.dto.integrity.ProviderModelDto;
import com.llm.nlp.entity.integrity.ProviderModel;
import com.llm.nlp.mapper.integrity.ProviderModelMapper;
import com.llm.nlp.service.integrity.ProviderModelService;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProviderModelServiceImpl implements ProviderModelService {

    @Resource
    private ProviderModelMapper providerModelMapper;


    @Override
    public Map<String, List<String>> getProviderModels(Long providerId) {
        if (providerId == null) {
            return Collections.emptyMap();
        }

        List<ProviderModel> models = providerModelMapper.selectByProviderId(providerId);

        return models.stream()
                .collect(Collectors.groupingBy(
                        model -> model.getModelId().split("/")[0].toUpperCase(),
                        Collectors.mapping(ProviderModel::getModelId, Collectors.toList())
                ));
    }

    @Override
    @Transactional
    public boolean addProviderModel(ProviderModelDto providerModelDto) {
        if (providerModelDto == null || providerModelDto.getProviderId() == null || providerModelDto.getModelId() == null) {
            return false;
        }

        // 校验模型ID格式
        String modelId = providerModelDto.getModelId();
        if (!isValidModelId(modelId)) {
            throw new RuntimeException("模型ID格式错误，必须是 provider/model 格式");
        }

        // 校验同一服务商下模型ID是否已存在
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
    public boolean deleteProviderModel(Long id) {
        if (id == null) {
            return false;
        }
        return providerModelMapper.deleteById(id) > 0;
    }

    @Override
    public List<ModelDto> getModelList() {
        return providerModelMapper.queryModelList();
    }

    private boolean isValidModelId(String modelId) {
        if (modelId == null || modelId.trim().isEmpty()) {
            return false;
        }

        String[] parts = modelId.split("/");
        // 检查是否只包含一个/，且前后都不为空
        return parts.length == 2 && !parts[0].trim().isEmpty() && !parts[1].trim().isEmpty();
    }
} 