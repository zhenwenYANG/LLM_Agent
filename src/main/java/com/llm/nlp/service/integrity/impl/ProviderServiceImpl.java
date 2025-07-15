package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.ProviderDto;
import com.llm.nlp.entity.integrity.Provider;
import com.llm.nlp.mapper.integrity.ProviderMapper;
import com.llm.nlp.service.integrity.ProviderService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

@Service
public class ProviderServiceImpl implements ProviderService {
    
    private final ProviderMapper providerMapper;
    
    public ProviderServiceImpl(ProviderMapper providerMapper) {
        this.providerMapper = providerMapper;
    }
    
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
    public boolean deleteProvider(Long id) {
        if (id == null) {
            return false;
        }
        return providerMapper.deleteById(id) > 0;
    }
} 