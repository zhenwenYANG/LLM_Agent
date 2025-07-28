package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.ProviderModelDto;
import com.llm.nlp.entity.integrity.ProviderModel;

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

    /**
     * 检查服务商下的模型是否有绑定到智能体或知识库
     *
     * @param providerId 服务商ID
     * @return 绑定的模型列表信息
     */
    List<String> checkModelBindings(Long providerId);

    /**
     * 删除服务商下的所有模型
     *
     * @param providerId 服务商ID
     * @return 是否成功
     */
    boolean deleteByProviderId(Long providerId);
}