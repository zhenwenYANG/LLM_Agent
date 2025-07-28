package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.ProviderDto;
import com.llm.nlp.entity.integrity.Provider;
import com.llm.nlp.mapper.integrity.ProviderMapper;
import com.llm.nlp.service.integrity.ProviderModelService;
import com.llm.nlp.service.integrity.ProviderService;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProviderServiceImpl implements ProviderService {

    @Resource
    private ProviderMapper providerMapper;
    
    @Resource
    private ProviderModelService providerModelService;

    @Override
    public List<Provider> getAllProviders(String name) {
        return providerMapper.selectAll(name);
    }

    @Override
    public Provider getProviderById(Long id) {
        if (id == null) {
            return null;
        }
        return providerMapper.selectById(id);
    }

    @Override
    @Transactional
    public boolean addProvider(ProviderDto providerDto) {
        if (providerDto == null || providerDto.getName() == null) {
            return false;
        }

        // 检查名称是否已存在
        if (providerMapper.checkNameExists(providerDto.getName(), null) > 0) {
            throw new RuntimeException("服务商名称已存在");
        }

        Provider provider = new Provider();
        BeanUtils.copyProperties(providerDto, provider);
        provider.setCreateTime(LocalDateTime.now());

        return providerMapper.insert(provider) > 0;
    }

    @Override
    @Transactional
    public boolean updateProvider(ProviderDto providerDto) {
        if (providerDto == null || providerDto.getId() == null || providerDto.getName() == null) {
            return false;
        }

        // 检查名称是否已存在(排除自身)
        if (providerMapper.checkNameExists(providerDto.getName(), providerDto.getId()) > 0) {
            throw new RuntimeException("服务商名称已存在");
        }

        Provider provider = new Provider();
        BeanUtils.copyProperties(providerDto, provider);

        return providerMapper.update(provider) > 0;
    }

    @Override
    @Transactional
    public Map<String, Object> deleteProvider(Long id) {
        Map<String, Object> result = new HashMap<>();
        
        if (id == null) {
            result.put("success", false);
            result.put("message", "服务商ID不能为空");
            return result;
        }
        
        // 检查服务商下的模型是否有绑定
        List<String> boundModelNames = providerModelService.checkModelBindings(id);
        if (!boundModelNames.isEmpty()) {
            String modelNamesStr = String.join("、", boundModelNames);
            result.put("success", false);
            result.put("message", "无法删除服务商，请先检查智能体或知识库配置并解绑以下模型：" + modelNamesStr);
            return result;
        }
        
        // 先删除服务商下的所有模型
        providerModelService.deleteByProviderId(id);
        
        // 再删除服务商
        boolean deleted = providerMapper.deleteById(id) > 0;
        result.put("success", deleted);
        result.put("message", deleted ? "删除成功" : "删除失败");
        return result;
    }
} 