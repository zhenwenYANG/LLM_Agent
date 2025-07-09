package com.llm.nlp.controller;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.UpdateFieldDescriptionsDto;
import com.llm.nlp.dto.ApiAllDescriptionsDto;
import com.llm.nlp.entity.ApiFieldDescription;
import com.llm.nlp.entity.ApiParamDescription;
import com.llm.nlp.entity.ApiInfo;
import com.llm.nlp.service.ApiFieldDescriptionService;
import com.llm.nlp.service.ApiParamDescriptionService;
import com.llm.nlp.service.ApiInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/field-description")
public class ApiFieldDescriptionController {
    
    @Autowired
    private ApiFieldDescriptionService apiFieldDescriptionService;
    
    @Autowired
    private ApiParamDescriptionService apiParamDescriptionService;
    
    @Autowired
    private ApiInfoService apiInfoService;
    
    /**
     * 创建字段描述
     */
    @PostMapping
    public ApiResult<Long> createFieldDescription(@RequestBody ApiFieldDescription fieldDescription) {
        try {
            Long id = apiFieldDescriptionService.createFieldDescription(fieldDescription);
            if (id != null) {
                return ApiResult.success(id);
            } else {
                return ApiResult.error("创建失败");
            }
        } catch (Exception e) {
            return ApiResult.error("创建异常: " + e.getMessage());
        }
    }
    
    /**
     * 批量创建字段描述
     */
    @PostMapping("/batch")
    public ApiResult<Boolean> batchCreateFieldDescriptions(@RequestBody List<ApiFieldDescription> fieldDescriptions) {
        try {
            boolean result = apiFieldDescriptionService.batchCreateFieldDescriptions(fieldDescriptions);
            return result ? ApiResult.success(true) : ApiResult.error("批量创建失败");
        } catch (Exception e) {
            return ApiResult.error("批量创建异常: " + e.getMessage());
        }
    }
    
    /**
     * 更新字段描述
     */
    @PutMapping("/{id}")
    public ApiResult<Boolean> updateFieldDescription(@PathVariable Long id, @RequestBody ApiFieldDescription fieldDescription) {
        try {
            fieldDescription.setId(id);
            boolean result = apiFieldDescriptionService.updateFieldDescription(fieldDescription);
            return result ? ApiResult.success(true) : ApiResult.error("更新失败");
        } catch (Exception e) {
            return ApiResult.error("更新异常: " + e.getMessage());
        }
    }
    
    /**
     * 删除字段描述
     */
    @DeleteMapping("/{id}")
    public ApiResult<Boolean> deleteFieldDescription(@PathVariable Long id) {
        try {
            boolean result = apiFieldDescriptionService.deleteFieldDescription(id);
            return result ? ApiResult.success(true) : ApiResult.error("删除失败");
        } catch (Exception e) {
            return ApiResult.error("删除异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据API ID删除所有字段描述
     */
    @DeleteMapping("/api/{apiId}")
    public ApiResult<Boolean> deleteFieldDescriptionsByApiId(@PathVariable Long apiId) {
        try {
            boolean result = apiFieldDescriptionService.deleteFieldDescriptionsByApiId(apiId);
            return result ? ApiResult.success(true) : ApiResult.error("删除失败");
        } catch (Exception e) {
            return ApiResult.error("删除异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据API ID更新所有字段描述（先删除再新增）
     */
    @PutMapping("/api/{apiId}/updateAll")
    public ApiResult<List<ApiFieldDescription>> updateAllFieldDescriptionsByApiId(
            @PathVariable Long apiId, 
            @RequestBody UpdateFieldDescriptionsDto dto) {
        try {
            List<ApiFieldDescription> result = apiFieldDescriptionService.updateAllFieldDescriptionsByApiId(apiId, dto);
            return ApiResult.success(result, "更新成功");
        } catch (Exception e) {
            return ApiResult.error("更新异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据ID获取字段描述
     */
    @GetMapping("/{id}")
    public ApiResult<ApiFieldDescription> getFieldDescription(@PathVariable Long id) {
        try {
            ApiFieldDescription fieldDescription = apiFieldDescriptionService.getFieldDescriptionById(id);
            return fieldDescription != null ? ApiResult.success(fieldDescription) : ApiResult.error("字段描述不存在");
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据API ID获取所有字段描述和参数描述
     */
    @GetMapping("/api/{apiId}")
    public ApiResult<ApiAllDescriptionsDto> getDescriptionsByApiId(@PathVariable Long apiId) {
        try {
            // 获取API基本信息
            ApiInfo apiInfo = apiInfoService.getApiInfoById(apiId);
            if (apiInfo == null) {
                return ApiResult.error("API不存在");
            }
            
            // 获取字段描述（返回参数描述）
            List<ApiFieldDescription> fieldDescriptions = apiFieldDescriptionService.getFieldDescriptionsByApiId(apiId);
            
            // 获取参数描述（入参描述）
            List<ApiParamDescription> paramDescriptions = apiParamDescriptionService.getParamDescriptionsByApiId(apiId);
            
            // 组装返回数据
            ApiAllDescriptionsDto result = new ApiAllDescriptionsDto();
            result.setApiId(apiId);
            result.setApiName(apiInfo.getApiName());
            
            // 转换字段描述
            List<ApiAllDescriptionsDto.DescriptionDetailDto> fieldDetailDtos = new ArrayList<>();
            if (fieldDescriptions != null) {
                for (ApiFieldDescription fieldDesc : fieldDescriptions) {
                    ApiAllDescriptionsDto.DescriptionDetailDto dto = new ApiAllDescriptionsDto.DescriptionDetailDto();
                    dto.setId(fieldDesc.getId());
                    dto.setFieldName(fieldDesc.getFieldName());
                    dto.setFieldPath(fieldDesc.getFieldPath());
                    dto.setFieldDescription(fieldDesc.getFieldDescription());
                    dto.setCreateTime(fieldDesc.getCreateTime());
                    dto.setUpdateTime(fieldDesc.getUpdateTime());
                    fieldDetailDtos.add(dto);
                }
            }
            result.setFieldDescriptions(fieldDetailDtos);
            
            // 转换参数描述
            List<ApiAllDescriptionsDto.DescriptionDetailDto> paramDetailDtos = new ArrayList<>();
            if (paramDescriptions != null) {
                for (ApiParamDescription paramDesc : paramDescriptions) {
                    ApiAllDescriptionsDto.DescriptionDetailDto dto = new ApiAllDescriptionsDto.DescriptionDetailDto();
                    dto.setId(paramDesc.getId());
                    dto.setFieldName(paramDesc.getFieldName());
                    dto.setFieldPath(paramDesc.getFieldPath());
                    dto.setFieldDescription(paramDesc.getFieldDescription());
                    dto.setCreateTime(paramDesc.getCreateTime());
                    dto.setUpdateTime(paramDesc.getUpdateTime());
                    paramDetailDtos.add(dto);
                }
            }
            result.setParamDescriptions(paramDetailDtos);
            
            return ApiResult.success(result);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 获取所有字段描述
     */
    @GetMapping
    public ApiResult<List<ApiFieldDescription>> getAllFieldDescriptions() {
        try {
            List<ApiFieldDescription> list = apiFieldDescriptionService.getAllFieldDescriptions();
            return ApiResult.success(list);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
} 