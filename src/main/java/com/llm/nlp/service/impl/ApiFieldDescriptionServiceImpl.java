package com.llm.nlp.service.impl;

import com.llm.nlp.dto.UpdateFieldDescriptionsDto;
import com.llm.nlp.entity.ApiFieldDescription;
import com.llm.nlp.mapper.ApiFieldDescriptionMapper;
import com.llm.nlp.service.ApiFieldDescriptionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;

@Service
public class ApiFieldDescriptionServiceImpl implements ApiFieldDescriptionService {
    
    @Autowired
    private ApiFieldDescriptionMapper apiFieldDescriptionMapper;
    
    @Override
    public Long createFieldDescription(ApiFieldDescription fieldDescription) {
        int result = apiFieldDescriptionMapper.insert(fieldDescription);
        return result > 0 ? fieldDescription.getId() : null;
    }
    
    @Override
    @Transactional
    public boolean batchCreateFieldDescriptions(List<ApiFieldDescription> fieldDescriptions) {
        if (fieldDescriptions == null || fieldDescriptions.isEmpty()) {
            return false;
        }
        
        for (ApiFieldDescription fieldDescription : fieldDescriptions) {
            int result = apiFieldDescriptionMapper.insert(fieldDescription);
            if (result <= 0) {
                return false;
            }
        }
        return true;
    }
    
    @Override
    public boolean updateFieldDescription(ApiFieldDescription fieldDescription) {
        return apiFieldDescriptionMapper.updateById(fieldDescription) > 0;
    }
    
    @Override
    public boolean deleteFieldDescription(Long id) {
        return apiFieldDescriptionMapper.deleteById(id) > 0;
    }
    
    @Override
    public boolean deleteFieldDescriptionsByApiId(Long apiId) {
        return apiFieldDescriptionMapper.deleteByApiId(apiId) >= 0;
    }
    
    @Override
    @Transactional
    public List<ApiFieldDescription> updateAllFieldDescriptionsByApiId(Long apiId, UpdateFieldDescriptionsDto dto) {
        // 1. 先删除该API ID对应的所有字段描述
        apiFieldDescriptionMapper.deleteByApiId(apiId);
        
        // 2. 新增新的字段描述信息
        List<ApiFieldDescription> newFieldDescriptions = new ArrayList<>();
        if (dto.getFieldDescriptions() != null && !dto.getFieldDescriptions().isEmpty()) {
            for (UpdateFieldDescriptionsDto.FieldDescriptionDto fieldDto : dto.getFieldDescriptions()) {
                ApiFieldDescription fieldDescription = new ApiFieldDescription();
                fieldDescription.setApiId(apiId);
                fieldDescription.setFieldName(fieldDto.getFieldName());
                fieldDescription.setFieldPath(fieldDto.getFieldPath());
                fieldDescription.setFieldDescription(fieldDto.getFieldDescription());
                
                int result = apiFieldDescriptionMapper.insert(fieldDescription);
                if (result <= 0) {
                    throw new RuntimeException("创建字段描述失败");
                }
                newFieldDescriptions.add(fieldDescription);
            }
        }
        
        // 3. 重新查询获取完整的字段描述信息（包含ID和时间戳）
        return apiFieldDescriptionMapper.selectByApiId(apiId);
    }
    
    @Override
    public ApiFieldDescription getFieldDescriptionById(Long id) {
        return apiFieldDescriptionMapper.selectById(id);
    }
    
    @Override
    public List<ApiFieldDescription> getFieldDescriptionsByApiId(Long apiId) {
        return apiFieldDescriptionMapper.selectByApiId(apiId);
    }
    
    @Override
    public List<ApiFieldDescription> getAllFieldDescriptions() {
        return apiFieldDescriptionMapper.selectAll();
    }
} 