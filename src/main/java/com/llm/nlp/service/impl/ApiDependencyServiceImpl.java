package com.llm.nlp.service.impl;

import com.llm.nlp.entity.ApiDependency;
import com.llm.nlp.mapper.ApiDependencyMapper;
import com.llm.nlp.mapper.ApiInfoMapper;
import com.llm.nlp.service.ApiDependencyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Implementation of ApiDependencyService.
 */
@Service
public class ApiDependencyServiceImpl implements ApiDependencyService {

    @Autowired
    private ApiDependencyMapper dependencyMapper;

    @Autowired
    private ApiInfoMapper apiInfoMapper;

    @Override
    @Transactional
    public boolean addDependencies(Long apiId, List<ApiDependency> dependencyList) {
        // 校验当前 API 是否存在
        if (apiInfoMapper.selectById(apiId) == null) {
            throw new IllegalArgumentException("apiId=" + apiId + " 不存在，无法添加依赖");
        }
        if (dependencyList == null || dependencyList.isEmpty()) {
            return true; // nothing to insert
        }
        // 校验依赖 API 是否存在
        for (ApiDependency dep : dependencyList) {
            if (apiInfoMapper.selectById(dep.getDependsOn()) == null) {
                throw new IllegalArgumentException("依赖 API 不存在，id=" + dep.getDependsOn());
            }
            dep.setApiId(apiId);
        }
        return dependencyMapper.insertBatch(dependencyList) > 0;
    }

    @Override
    @Transactional
    public boolean updateDependencies(Long apiId, List<ApiDependency> dependencyList) {
        // 先删除旧依赖
        dependencyMapper.deleteByApiId(apiId);
        // 如果新的依赖为空，则直接返回
        if (dependencyList == null || dependencyList.isEmpty()) {
            return true;
        }
        return addDependencies(apiId, dependencyList);
    }

    @Override
    public List<ApiDependency> getDependencies(Long apiId) {
        return dependencyMapper.selectByApiId(apiId);
    }
}
