package com.llm.nlp.service.impl;

import com.llm.nlp.dto.UpdateFieldDescriptionsDto;
import com.llm.nlp.entity.ApiParamDescription;
import com.llm.nlp.mapper.ApiParamDescriptionMapper;
import com.llm.nlp.service.ApiParamDescriptionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;

@Service
public class ApiParamDescriptionServiceImpl implements ApiParamDescriptionService {
    
    @Autowired
    private ApiParamDescriptionMapper apiParamDescriptionMapper;
    
    @Override
    public Long createParamDescription(ApiParamDescription paramDescription) {
        // 校验：当来源类型为 default 时，必须提供 optionValues
        if ("default".equalsIgnoreCase(paramDescription.getSourceType())) {
            if (paramDescription.getOptionValues() == null || paramDescription.getOptionValues().trim().isEmpty()) {
                throw new IllegalArgumentException("当 sourceType=default 时，必须提供 optionValues(JSON)");
            }
        }
        int result = apiParamDescriptionMapper.insert(paramDescription);
        return result > 0 ? paramDescription.getId() : null;
    }
    
    @Override
    @Transactional
    public boolean batchCreateParamDescriptions(List<ApiParamDescription> paramDescriptions) {
        if (paramDescriptions == null || paramDescriptions.isEmpty()) {
            return false;
        }
        
        for (ApiParamDescription paramDescription : paramDescriptions) {
            if ("default".equalsIgnoreCase(paramDescription.getSourceType())) {
                if (paramDescription.getOptionValues() == null || paramDescription.getOptionValues().trim().isEmpty()) {
                    throw new IllegalArgumentException("当 sourceType=default 时，必须提供 optionValues(JSON)");
                }
            }
            int result = apiParamDescriptionMapper.insert(paramDescription);
            if (result <= 0) {
                return false;
            }
        }
        return true;
    }
    
    @Override
    public boolean updateParamDescription(ApiParamDescription paramDescription) {
        if ("default".equalsIgnoreCase(paramDescription.getSourceType())) {
            if (paramDescription.getOptionValues() == null || paramDescription.getOptionValues().trim().isEmpty()) {
                throw new IllegalArgumentException("当 sourceType=default 时，必须提供 optionValues(JSON)");
            }
        }
        return apiParamDescriptionMapper.updateById(paramDescription) > 0;
    }
    
    @Override
    public boolean deleteParamDescription(Long id) {
        return apiParamDescriptionMapper.deleteById(id) > 0;
    }
    
    @Override
    public boolean deleteParamDescriptionsByApiId(Long apiId) {
        return apiParamDescriptionMapper.deleteByApiId(apiId) >= 0;
    }
    
    @Override
    @Transactional
    public List<ApiParamDescription> updateAllParamDescriptionsByApiId(Long apiId, UpdateFieldDescriptionsDto dto) {
        // 1. 先删除该API ID对应的所有参数描述
        apiParamDescriptionMapper.deleteByApiId(apiId);
        
        // 2. 新增新的参数描述信息
        List<ApiParamDescription> newParamDescriptions = new ArrayList<>();
        if (dto.getFieldDescriptions() != null && !dto.getFieldDescriptions().isEmpty()) {
            for (UpdateFieldDescriptionsDto.FieldDescriptionDto fieldDto : dto.getFieldDescriptions()) {
                ApiParamDescription paramDescription = new ApiParamDescription();
                paramDescription.setApiId(apiId);
                paramDescription.setFieldName(fieldDto.getFieldName());
                paramDescription.setFieldPath(fieldDto.getFieldPath());
                paramDescription.setFieldDescription(fieldDto.getFieldDescription());
                paramDescription.setSourceType(fieldDto.getSourceType());
                paramDescription.setOptionValues(fieldDto.getOptionValues());
                
                if ("default".equalsIgnoreCase(paramDescription.getSourceType())) {
                    if (paramDescription.getOptionValues() == null || paramDescription.getOptionValues().trim().isEmpty()) {
                        throw new IllegalArgumentException("当 sourceType=default 时，必须提供 optionValues(JSON)");
                    }
                }
                int result = apiParamDescriptionMapper.insert(paramDescription);
                if (result <= 0) {
                    throw new RuntimeException("创建参数描述失败");
                }
                newParamDescriptions.add(paramDescription);
            }
        }
        
        // 3. 重新查询获取完整的参数描述信息（包含ID和时间戳）
        return apiParamDescriptionMapper.selectByApiId(apiId);
    }
    
    @Override
    public ApiParamDescription getParamDescriptionById(Long id) {
        return apiParamDescriptionMapper.selectById(id);
    }
    
    @Override
    public List<ApiParamDescription> getParamDescriptionsByApiId(Long apiId) {
        return apiParamDescriptionMapper.selectByApiId(apiId);
    }
    
    @Override
    public List<ApiParamDescription> getAllParamDescriptions() {
        return apiParamDescriptionMapper.selectAll();
    }
} 