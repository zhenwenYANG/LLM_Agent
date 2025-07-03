package com.llm.nlp.service.impl;

import com.llm.nlp.dto.ApiInfoDetailDto;
import com.llm.nlp.dto.ApiInfoWithDescriptionsDto;
import com.llm.nlp.entity.ApiFieldDescription;
import com.llm.nlp.entity.ApiInfo;
import com.llm.nlp.mapper.ApiInfoMapper;
import com.llm.nlp.service.ApiFieldDescriptionService;
import com.llm.nlp.service.ApiInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.ArrayList;
import java.util.List;

@Service
public class ApiInfoServiceImpl implements ApiInfoService {
    
    @Autowired
    private ApiInfoMapper apiInfoMapper;
    
    @Autowired
    private ApiFieldDescriptionService apiFieldDescriptionService;
    
    @Override
    public Long createApiInfo(ApiInfo apiInfo) {
        int result = apiInfoMapper.insert(apiInfo);
        return result > 0 ? apiInfo.getId() : null;
    }
    
    @Override
    @Transactional
    public ApiInfoDetailDto createApiInfoWithDescriptions(ApiInfoWithDescriptionsDto dto) {
        // 0. 校验URL唯一性
        if (dto.getRequestUrl() != null && !dto.getRequestUrl().trim().isEmpty()) {
            ApiInfo existingApi = apiInfoMapper.selectByRequestUrl(dto.getRequestUrl());
            if (existingApi != null) {
                throw new RuntimeException("该URL已经存在，不能重复添加：" + dto.getRequestUrl());
            }
        }
        
        // 1. 创建API信息
        ApiInfo apiInfo = new ApiInfo();
        apiInfo.setApiName(dto.getApiName());
        apiInfo.setRequestUrl(dto.getRequestUrl());
        apiInfo.setRequestMethod(dto.getRequestMethod());
        apiInfo.setRequestBody(dto.getRequestBody());
        
        int result = apiInfoMapper.insert(apiInfo);
        if (result <= 0) {
            throw new RuntimeException("创建API信息失败");
        }
        
        Long apiId = apiInfo.getId();
        
        // 2. 创建字段描述信息
        List<ApiFieldDescription> createdFieldDescriptions = new ArrayList<>();
        if (dto.getFieldDescriptions() != null && !dto.getFieldDescriptions().isEmpty()) {
            List<ApiFieldDescription> fieldDescriptions = new ArrayList<>();
            
            for (ApiInfoWithDescriptionsDto.FieldDescriptionDto fieldDto : dto.getFieldDescriptions()) {
                ApiFieldDescription fieldDescription = new ApiFieldDescription();
                fieldDescription.setApiId(apiId);
                fieldDescription.setFieldName(fieldDto.getFieldName());
                fieldDescription.setFieldPath(fieldDto.getFieldPath());
                fieldDescription.setFieldDescription(fieldDto.getFieldDescription());
                fieldDescriptions.add(fieldDescription);
            }
            
            boolean batchResult = apiFieldDescriptionService.batchCreateFieldDescriptions(fieldDescriptions);
            if (!batchResult) {
                throw new RuntimeException("创建字段描述失败");
            }
            
            // 获取创建后的字段描述信息（包含ID和时间戳）
            createdFieldDescriptions = apiFieldDescriptionService.getFieldDescriptionsByApiId(apiId);
        }
        
        // 3. 重新查询API信息以获取创建时间等信息
        ApiInfo createdApiInfo = apiInfoMapper.selectById(apiId);
        
        // 4. 组装返回的详细信息
        ApiInfoDetailDto detailDto = new ApiInfoDetailDto();
        detailDto.setId(createdApiInfo.getId());
        detailDto.setApiName(createdApiInfo.getApiName());
        detailDto.setRequestUrl(createdApiInfo.getRequestUrl());
        detailDto.setRequestMethod(createdApiInfo.getRequestMethod());
        detailDto.setRequestBody(createdApiInfo.getRequestBody());
        detailDto.setCreateTime(createdApiInfo.getCreateTime());
        detailDto.setUpdateTime(createdApiInfo.getUpdateTime());
        
        // 5. 转换字段描述信息
        List<ApiInfoDetailDto.FieldDescriptionDetailDto> fieldDetailDtos = new ArrayList<>();
        for (ApiFieldDescription fieldDesc : createdFieldDescriptions) {
            ApiInfoDetailDto.FieldDescriptionDetailDto fieldDetailDto = new ApiInfoDetailDto.FieldDescriptionDetailDto();
            fieldDetailDto.setId(fieldDesc.getId());
            fieldDetailDto.setFieldName(fieldDesc.getFieldName());
            fieldDetailDto.setFieldPath(fieldDesc.getFieldPath());
            fieldDetailDto.setFieldDescription(fieldDesc.getFieldDescription());
            fieldDetailDto.setCreateTime(fieldDesc.getCreateTime());
            fieldDetailDto.setUpdateTime(fieldDesc.getUpdateTime());
            fieldDetailDtos.add(fieldDetailDto);
        }
        detailDto.setFieldDescriptions(fieldDetailDtos);
        
        return detailDto;
    }
    
    @Override
    public boolean updateApiInfo(ApiInfo apiInfo) {
        return apiInfoMapper.updateById(apiInfo) > 0;
    }
    
    @Override
    public boolean deleteApiInfo(Long id) {
        return apiInfoMapper.deleteById(id) > 0;
    }
    
    @Override
    public ApiInfo getApiInfoById(Long id) {
        return apiInfoMapper.selectById(id);
    }
    
    @Override
    public ApiInfoDetailDto getApiInfoDetailById(Long id) {
        // 1. 获取API基本信息
        ApiInfo apiInfo = apiInfoMapper.selectById(id);
        if (apiInfo == null) {
            return null;
        }
        
        // 2. 获取字段描述信息
        List<ApiFieldDescription> fieldDescriptions = apiFieldDescriptionService.getFieldDescriptionsByApiId(id);
        
        // 3. 组装详细信息
        ApiInfoDetailDto detailDto = new ApiInfoDetailDto();
        detailDto.setId(apiInfo.getId());
        detailDto.setApiName(apiInfo.getApiName());
        detailDto.setRequestUrl(apiInfo.getRequestUrl());
        detailDto.setRequestMethod(apiInfo.getRequestMethod());
        detailDto.setRequestBody(apiInfo.getRequestBody());
        detailDto.setCreateTime(apiInfo.getCreateTime());
        detailDto.setUpdateTime(apiInfo.getUpdateTime());
        
        // 4. 转换字段描述信息
        List<ApiInfoDetailDto.FieldDescriptionDetailDto> fieldDetailDtos = new ArrayList<>();
        if (fieldDescriptions != null) {
            for (ApiFieldDescription fieldDesc : fieldDescriptions) {
                ApiInfoDetailDto.FieldDescriptionDetailDto fieldDetailDto = new ApiInfoDetailDto.FieldDescriptionDetailDto();
                fieldDetailDto.setId(fieldDesc.getId());
                fieldDetailDto.setFieldName(fieldDesc.getFieldName());
                fieldDetailDto.setFieldPath(fieldDesc.getFieldPath());
                fieldDetailDto.setFieldDescription(fieldDesc.getFieldDescription());
                fieldDetailDto.setCreateTime(fieldDesc.getCreateTime());
                fieldDetailDto.setUpdateTime(fieldDesc.getUpdateTime());
                fieldDetailDtos.add(fieldDetailDto);
            }
        }
        detailDto.setFieldDescriptions(fieldDetailDtos);
        
        return detailDto;
    }
    
    @Override
    public List<ApiInfo> getAllApiInfo() {
        return apiInfoMapper.selectAll();
    }
    
    @Override
    public List<ApiInfo> getApiInfoByPage(int page, int size) {
        int offset = (page - 1) * size;
        return apiInfoMapper.selectByPage(offset, size);
    }
    
    @Override
    public int getTotalCount() {
        return apiInfoMapper.count();
    }
} 