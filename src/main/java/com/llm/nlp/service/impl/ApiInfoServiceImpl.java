package com.llm.nlp.service.impl;

import com.llm.nlp.dto.ApiInfoDetailDto;
import com.llm.nlp.dto.ApiInfoWithDescriptionsDto;
import com.llm.nlp.entity.ApiCategoryRelation;
import com.llm.nlp.entity.ApiFieldDescription;
import com.llm.nlp.entity.ApiInfo;
import com.llm.nlp.entity.ApiParamDescription;
import com.llm.nlp.entity.ApiDependency;
import com.llm.nlp.mapper.ApiCategoryRelationMapper;
import com.llm.nlp.mapper.ApiDependencyMapper;
import com.llm.nlp.mapper.ApiInfoMapper;
import com.llm.nlp.service.ApiFieldDescriptionService;
import com.llm.nlp.service.ApiInfoService;
import com.llm.nlp.service.ApiParamDescriptionService;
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

    @Autowired
    private ApiParamDescriptionService apiParamDescriptionService;

    @Autowired
    private ApiCategoryRelationMapper categoryRelationMapper;

    @Autowired
    private ApiDependencyMapper apiDependencyMapper;

    @Override
    @Transactional
    public Long createApiInfo(ApiInfo apiInfo) {
        int result = apiInfoMapper.insert(apiInfo);
        if (result > 0) {
            Long apiId = apiInfo.getId();

            // 如果传了目录ID，则绑定到目录
            if (apiInfo.getCategoryId() != null) {
                ApiCategoryRelation relation = new ApiCategoryRelation();
                relation.setApiId(apiId);
                relation.setCategoryId(apiInfo.getCategoryId());
                categoryRelationMapper.insert(relation);
            }

            return apiId;
        }
        return null;
    }

    @Override
    @Transactional
    public ApiInfoDetailDto createApiInfoWithDescriptions(ApiInfoWithDescriptionsDto dto) {
        // 0. 校验URL唯一性
        if (dto.getRequestUrl() != null && !dto.getRequestUrl().trim().isEmpty()) {
            ApiInfo existingApi = apiInfoMapper.selectByRequestUrl(dto.getRequestUrl(), dto.getUser());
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
        apiInfo.setUser(dto.getUser());
        apiInfo.setHeader(dto.getHeader());
        apiInfo.setCategoryId(dto.getCategoryId());
        apiInfo.setDescription(dto.getDescription());
        apiInfo.setIsParallel(dto.getIsParallel());
        apiInfo.setIsDisplay(dto.getIsDisplay());
        apiInfo.setResultExtract(dto.getResultExtract());

        int result = apiInfoMapper.insert(apiInfo);
        if (result <= 0) {
            throw new RuntimeException("创建API信息失败");
        }

        Long apiId = apiInfo.getId();

        // 1.5. 如果传了目录ID，则绑定到目录
        if (dto.getCategoryId() != null) {
            ApiCategoryRelation relation = new ApiCategoryRelation();
            relation.setApiId(apiId);
            relation.setCategoryId(dto.getCategoryId());
            categoryRelationMapper.insert(relation);
        }

        // 2. 创建字段描述信息（返回参数描述）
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

        // 2.5. 创建参数描述信息（入参描述）
        List<ApiParamDescription> createdParamDescriptions = new ArrayList<>();
        if (dto.getParamDescriptions() != null && !dto.getParamDescriptions().isEmpty()) {
            List<ApiParamDescription> paramDescriptions = new ArrayList<>();

            for (ApiInfoWithDescriptionsDto.FieldDescriptionDto paramDto : dto.getParamDescriptions()) {
                ApiParamDescription paramDescription = new ApiParamDescription();
                paramDescription.setApiId(apiId);
                paramDescription.setFieldName(paramDto.getFieldName());
                paramDescription.setFieldPath(paramDto.getFieldPath());
                paramDescription.setFieldDescription(paramDto.getFieldDescription());
                paramDescription.setSourceType(paramDto.getSourceType());
                paramDescription.setOptionValues(paramDto.getOptionValues());
                paramDescriptions.add(paramDescription);
            }

            boolean batchResult = apiParamDescriptionService.batchCreateParamDescriptions(paramDescriptions);
            if (!batchResult) {
                throw new RuntimeException("创建参数描述失败");
            }

            // 获取创建后的参数描述信息（包含ID和时间戳）
            createdParamDescriptions = apiParamDescriptionService.getParamDescriptionsByApiId(apiId);
        }

        // 2.8. 创建依赖关系
        if (dto.getDependencies() != null && !dto.getDependencies().isEmpty()) {
            List<com.llm.nlp.entity.ApiDependency> deps = new ArrayList<>();
            for (ApiInfoWithDescriptionsDto.DependencyDto depDto : dto.getDependencies()) {
                com.llm.nlp.entity.ApiDependency dep = new com.llm.nlp.entity.ApiDependency();
                dep.setApiId(apiId);
                dep.setDependsOn(depDto.getDependsOn());
                dep.setRequired(depDto.getRequired());
                deps.add(dep);
            }
            if (!deps.isEmpty()) {
                apiDependencyMapper.insertBatch(deps);
            }
        }

        // 3. 重新查询API信息以获取创建时间等信息
        ApiInfo createdApiInfo = apiInfoMapper.selectById(apiId);

        // 3.5. 查询API的目录关系以获取categoryId
        Long categoryId = getApiCategoryId(apiId);

        // 4. 组装返回的详细信息
        ApiInfoDetailDto detailDto = new ApiInfoDetailDto();
        detailDto.setId(createdApiInfo.getId());
        detailDto.setApiName(createdApiInfo.getApiName());
        detailDto.setRequestUrl(createdApiInfo.getRequestUrl());
        detailDto.setRequestMethod(createdApiInfo.getRequestMethod());
        detailDto.setRequestBody(createdApiInfo.getRequestBody());
        detailDto.setUser(createdApiInfo.getUser());
        detailDto.setHeader(createdApiInfo.getHeader());
        detailDto.setIsDisplay(createdApiInfo.getIsDisplay());
        detailDto.setCategoryId(categoryId);
        detailDto.setCreateTime(createdApiInfo.getCreateTime());
        detailDto.setUpdateTime(createdApiInfo.getUpdateTime());

        // 5. 转换字段描述信息（返回参数描述）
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

        // 5.5. 转换参数描述信息（入参描述）
        List<ApiInfoDetailDto.FieldDescriptionDetailDto> paramDetailDtos = new ArrayList<>();
        for (ApiParamDescription paramDesc : createdParamDescriptions) {
            ApiInfoDetailDto.FieldDescriptionDetailDto paramDetailDto = new ApiInfoDetailDto.FieldDescriptionDetailDto();
            paramDetailDto.setId(paramDesc.getId());
            paramDetailDto.setFieldName(paramDesc.getFieldName());
            paramDetailDto.setFieldPath(paramDesc.getFieldPath());
            paramDetailDto.setFieldDescription(paramDesc.getFieldDescription());
            paramDetailDto.setSourceType(paramDesc.getSourceType());
            paramDetailDto.setOptionValues(paramDesc.getOptionValues());
            paramDetailDto.setCreateTime(paramDesc.getCreateTime());
            paramDetailDto.setUpdateTime(paramDesc.getUpdateTime());
            paramDetailDtos.add(paramDetailDto);
        }
        detailDto.setParamDescriptions(paramDetailDtos);

        // 5.6 转换依赖信息
        List<ApiInfoDetailDto.DependencyDetailDto> depDtos = new ArrayList<>();
        List<ApiDependency> depList = apiDependencyMapper.selectByApiId(apiId);
        for (ApiDependency dep : depList) {
            ApiInfoDetailDto.DependencyDetailDto dd = new ApiInfoDetailDto.DependencyDetailDto();
            dd.setDependsOn(dep.getDependsOn());
            dd.setRequired(dep.getRequired());
            // 查询依赖API名称
            ApiInfo depInfo = apiInfoMapper.selectById(dep.getDependsOn());
            if (depInfo != null) {
                dd.setApiName(depInfo.getApiName());
            }
            depDtos.add(dd);
        }
        detailDto.setDependencies(depDtos);

        return detailDto;
    }

    @Override
    public boolean updateApiInfo(ApiInfo apiInfo) {
        return apiInfoMapper.updateById(apiInfo) > 0;
    }

    @Override
    @Transactional
    public ApiInfoDetailDto updateApiInfoWithDescriptions(Long id, ApiInfoWithDescriptionsDto dto) {
        // 1. 检查API是否存在
        ApiInfo existingApi = apiInfoMapper.selectById(id);
        if (existingApi == null) {
            throw new RuntimeException("API信息不存在，ID: " + id);
        }

        // 2. 校验URL唯一性（如果URL有变更）
        if (dto.getRequestUrl() != null && !dto.getRequestUrl().trim().isEmpty()
                && !dto.getRequestUrl().equals(existingApi.getRequestUrl())) {
            ApiInfo urlCheckApi = apiInfoMapper.selectByRequestUrl(dto.getRequestUrl(), dto.getUser());
            if (urlCheckApi != null && !urlCheckApi.getId().equals(id)) {
                throw new RuntimeException("该URL已经存在，不能重复使用：" + dto.getRequestUrl());
            }
        }

        // 3. 更新API基本信息
        ApiInfo apiInfo = new ApiInfo();
        apiInfo.setId(id);
        apiInfo.setApiName(dto.getApiName());
        apiInfo.setRequestUrl(dto.getRequestUrl());
        apiInfo.setRequestMethod(dto.getRequestMethod());
        apiInfo.setRequestBody(dto.getRequestBody());
        apiInfo.setUser(dto.getUser());
        apiInfo.setHeader(dto.getHeader());
        apiInfo.setCategoryId(dto.getCategoryId());
        apiInfo.setDescription(dto.getDescription());
        apiInfo.setIsDisplay(dto.getIsDisplay());

        int updateResult = apiInfoMapper.updateById(apiInfo);
        if (updateResult <= 0) {
            throw new RuntimeException("更新API信息失败");
        }

        // 4. 处理目录关系
        // 删除原有的目录关系
        categoryRelationMapper.deleteByApiId(id);
        // 如果传了新的目录ID，则重新绑定
        if (dto.getCategoryId() != null) {
            ApiCategoryRelation relation = new ApiCategoryRelation();
            relation.setApiId(id);
            relation.setCategoryId(dto.getCategoryId());
            categoryRelationMapper.insert(relation);
        }

        // 5. 更新字段描述信息（先删除再创建）（返回参数描述）
        apiFieldDescriptionService.deleteFieldDescriptionsByApiId(id);

        List<ApiFieldDescription> createdFieldDescriptions = new ArrayList<>();
        if (dto.getFieldDescriptions() != null && !dto.getFieldDescriptions().isEmpty()) {
            List<ApiFieldDescription> fieldDescriptions = new ArrayList<>();

            for (ApiInfoWithDescriptionsDto.FieldDescriptionDto fieldDto : dto.getFieldDescriptions()) {
                ApiFieldDescription fieldDescription = new ApiFieldDescription();
                fieldDescription.setApiId(id);
                fieldDescription.setFieldName(fieldDto.getFieldName());
                fieldDescription.setFieldPath(fieldDto.getFieldPath());
                fieldDescription.setFieldDescription(fieldDto.getFieldDescription());
                fieldDescriptions.add(fieldDescription);
            }

            boolean batchResult = apiFieldDescriptionService.batchCreateFieldDescriptions(fieldDescriptions);
            if (!batchResult) {
                throw new RuntimeException("更新字段描述失败");
            }

            // 获取创建后的字段描述信息（包含ID和时间戳）
            createdFieldDescriptions = apiFieldDescriptionService.getFieldDescriptionsByApiId(id);
        }

        // 5.5. 更新参数描述信息（先删除再创建）（入参描述）
        apiParamDescriptionService.deleteParamDescriptionsByApiId(id);

        List<ApiParamDescription> createdParamDescriptions = new ArrayList<>();
        if (dto.getParamDescriptions() != null && !dto.getParamDescriptions().isEmpty()) {
            List<ApiParamDescription> paramDescriptions = new ArrayList<>();

            for (ApiInfoWithDescriptionsDto.FieldDescriptionDto paramDto : dto.getParamDescriptions()) {
                ApiParamDescription paramDescription = new ApiParamDescription();
                paramDescription.setApiId(id);
                paramDescription.setFieldName(paramDto.getFieldName());
                paramDescription.setFieldPath(paramDto.getFieldPath());
                paramDescription.setFieldDescription(paramDto.getFieldDescription());
                paramDescription.setSourceType(paramDto.getSourceType());
                paramDescription.setOptionValues(paramDto.getOptionValues());
                paramDescriptions.add(paramDescription);
            }

            boolean batchResult = apiParamDescriptionService.batchCreateParamDescriptions(paramDescriptions);
            if (!batchResult) {
                throw new RuntimeException("更新参数描述失败");
            }

            // 获取创建后的参数描述信息（包含ID和时间戳）
            createdParamDescriptions = apiParamDescriptionService.getParamDescriptionsByApiId(id);
        }

        // 6. 重新查询API信息以获取更新时间等信息
        ApiInfo updatedApiInfo = apiInfoMapper.selectById(id);

        // 6.5. 查询API的目录关系以获取categoryId
        Long categoryId = getApiCategoryId(id);

        // 7. 组装返回的详细信息
        ApiInfoDetailDto detailDto = new ApiInfoDetailDto();
        detailDto.setId(updatedApiInfo.getId());
        detailDto.setApiName(updatedApiInfo.getApiName());
        detailDto.setRequestUrl(updatedApiInfo.getRequestUrl());
        detailDto.setRequestMethod(updatedApiInfo.getRequestMethod());
        detailDto.setRequestBody(updatedApiInfo.getRequestBody());
        detailDto.setUser(updatedApiInfo.getUser());
        detailDto.setHeader(updatedApiInfo.getHeader());
        detailDto.setIsDisplay(updatedApiInfo.getIsDisplay());
        detailDto.setCategoryId(categoryId);
        detailDto.setCreateTime(updatedApiInfo.getCreateTime());
        detailDto.setUpdateTime(updatedApiInfo.getUpdateTime());

        // 8. 转换字段描述信息（返回参数描述）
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

        // 8.5. 转换参数描述信息（入参描述）
        List<ApiInfoDetailDto.FieldDescriptionDetailDto> paramDetailDtos = new ArrayList<>();
        for (ApiParamDescription paramDesc : createdParamDescriptions) {
            ApiInfoDetailDto.FieldDescriptionDetailDto paramDetailDto = new ApiInfoDetailDto.FieldDescriptionDetailDto();
            paramDetailDto.setId(paramDesc.getId());
            paramDetailDto.setFieldName(paramDesc.getFieldName());
            paramDetailDto.setFieldPath(paramDesc.getFieldPath());
            paramDetailDto.setFieldDescription(paramDesc.getFieldDescription());
            paramDetailDto.setCreateTime(paramDesc.getCreateTime());
            paramDetailDto.setUpdateTime(paramDesc.getUpdateTime());
            paramDetailDtos.add(paramDetailDto);
        }
        detailDto.setParamDescriptions(paramDetailDtos);

        // 8.6 依赖信息
        List<ApiInfoDetailDto.DependencyDetailDto> depDtos = new ArrayList<>();
        List<ApiDependency> depList = apiDependencyMapper.selectByApiId(id);
        for (ApiDependency dep : depList) {
            ApiInfoDetailDto.DependencyDetailDto dd = new ApiInfoDetailDto.DependencyDetailDto();
            dd.setDependsOn(dep.getDependsOn());
            dd.setRequired(dep.getRequired());
            // 查询依赖API名称
            ApiInfo depInfo = apiInfoMapper.selectById(dep.getDependsOn());
            if (depInfo != null) {
                dd.setApiName(depInfo.getApiName());
            }
            depDtos.add(dd);
        }
        detailDto.setDependencies(depDtos);

        return detailDto;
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

        // 2. 获取字段描述信息（返回参数描述）
        List<ApiFieldDescription> fieldDescriptions = apiFieldDescriptionService.getFieldDescriptionsByApiId(id);

        // 2.5. 获取参数描述信息（入参描述）
        List<ApiParamDescription> paramDescriptions = apiParamDescriptionService.getParamDescriptionsByApiId(id);

        // 2.7. 查询API的目录关系以获取categoryId
        Long categoryId = getApiCategoryId(id);

        // 3. 组装详细信息
        ApiInfoDetailDto detailDto = new ApiInfoDetailDto();
        detailDto.setId(apiInfo.getId());
        detailDto.setApiName(apiInfo.getApiName());
        detailDto.setRequestUrl(apiInfo.getRequestUrl());
        detailDto.setRequestMethod(apiInfo.getRequestMethod());
        detailDto.setRequestBody(apiInfo.getRequestBody());
        detailDto.setUser(apiInfo.getUser());
        detailDto.setHeader(apiInfo.getHeader());
        detailDto.setIsDisplay(apiInfo.getIsDisplay());
        detailDto.setCategoryId(categoryId);
        detailDto.setCreateTime(apiInfo.getCreateTime());
        detailDto.setUpdateTime(apiInfo.getUpdateTime());
        detailDto.setDescription(apiInfo.getDescription());

        // 4. 转换字段描述信息（返回参数描述）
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

        // 4.5. 转换参数描述信息（入参描述）
        List<ApiInfoDetailDto.FieldDescriptionDetailDto> paramDetailDtos = new ArrayList<>();
        if (paramDescriptions != null) {
            for (ApiParamDescription paramDesc : paramDescriptions) {
                ApiInfoDetailDto.FieldDescriptionDetailDto paramDetailDto = new ApiInfoDetailDto.FieldDescriptionDetailDto();
                paramDetailDto.setId(paramDesc.getId());
                paramDetailDto.setFieldName(paramDesc.getFieldName());
                paramDetailDto.setFieldPath(paramDesc.getFieldPath());
                paramDetailDto.setFieldDescription(paramDesc.getFieldDescription());
                paramDetailDto.setSourceType(paramDesc.getSourceType());
                paramDetailDto.setOptionValues(paramDesc.getOptionValues());
                paramDetailDto.setCreateTime(paramDesc.getCreateTime());
                paramDetailDto.setUpdateTime(paramDesc.getUpdateTime());
                paramDetailDtos.add(paramDetailDto);
            }
        }
        detailDto.setParamDescriptions(paramDetailDtos);

        // 5. 依赖信息
        List<ApiInfoDetailDto.DependencyDetailDto> depDtos = new ArrayList<>();
        List<ApiDependency> depList = apiDependencyMapper.selectByApiId(id);
        for (ApiDependency dep : depList) {
            ApiInfoDetailDto.DependencyDetailDto dd = new ApiInfoDetailDto.DependencyDetailDto();
            dd.setDependsOn(dep.getDependsOn());
            dd.setRequired(dep.getRequired());
            // 查询依赖API名称
            ApiInfo depInfo = apiInfoMapper.selectById(dep.getDependsOn());
            if (depInfo != null) {
                dd.setApiName(depInfo.getApiName());
            }
            depDtos.add(dd);
        }
        detailDto.setDependencies(depDtos);

        return detailDto;
    }

    @Override
    public List<ApiInfo> getAllApiInfo(String user) {
        return apiInfoMapper.selectAll(user);
    }

    @Override
    public List<ApiInfo> getApiInfoByPage(int page, int size, String user) {
        int offset = (page - 1) * size;
        return apiInfoMapper.selectByPage(offset, size, user);
    }

    @Override
    public int getTotalCount(String user) {
        return apiInfoMapper.count(user);
    }

    /**
     * 获取API的目录ID（通过关联表查询）
     */
    private Long getApiCategoryId(Long apiId) {
        List<ApiCategoryRelation> relations = categoryRelationMapper.selectByApiId(apiId);
        if (relations != null && !relations.isEmpty()) {
            return relations.get(0).getCategoryId();
        }
        return null;
    }
} 