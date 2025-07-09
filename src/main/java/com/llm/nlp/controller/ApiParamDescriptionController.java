package com.llm.nlp.controller;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.UpdateFieldDescriptionsDto;
import com.llm.nlp.entity.ApiParamDescription;
import com.llm.nlp.service.ApiParamDescriptionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/param-description")
public class ApiParamDescriptionController {
    
    @Autowired
    private ApiParamDescriptionService apiParamDescriptionService;
    
    /**
     * 创建参数描述
     */
    @PostMapping
    public ApiResult<Long> createParamDescription(@RequestBody ApiParamDescription paramDescription) {
        try {
            Long id = apiParamDescriptionService.createParamDescription(paramDescription);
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
     * 批量创建参数描述
     */
    @PostMapping("/batch")
    public ApiResult<Boolean> batchCreateParamDescriptions(@RequestBody List<ApiParamDescription> paramDescriptions) {
        try {
            boolean result = apiParamDescriptionService.batchCreateParamDescriptions(paramDescriptions);
            return result ? ApiResult.success(true) : ApiResult.error("批量创建失败");
        } catch (Exception e) {
            return ApiResult.error("批量创建异常: " + e.getMessage());
        }
    }
    
    /**
     * 更新参数描述
     */
    @PutMapping("/{id}")
    public ApiResult<Boolean> updateParamDescription(@PathVariable Long id, @RequestBody ApiParamDescription paramDescription) {
        try {
            paramDescription.setId(id);
            boolean result = apiParamDescriptionService.updateParamDescription(paramDescription);
            return result ? ApiResult.success(true) : ApiResult.error("更新失败");
        } catch (Exception e) {
            return ApiResult.error("更新异常: " + e.getMessage());
        }
    }
    
    /**
     * 删除参数描述
     */
    @DeleteMapping("/{id}")
    public ApiResult<Boolean> deleteParamDescription(@PathVariable Long id) {
        try {
            boolean result = apiParamDescriptionService.deleteParamDescription(id);
            return result ? ApiResult.success(true) : ApiResult.error("删除失败");
        } catch (Exception e) {
            return ApiResult.error("删除异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据API ID删除所有参数描述
     */
    @DeleteMapping("/api/{apiId}")
    public ApiResult<Boolean> deleteParamDescriptionsByApiId(@PathVariable Long apiId) {
        try {
            boolean result = apiParamDescriptionService.deleteParamDescriptionsByApiId(apiId);
            return result ? ApiResult.success(true) : ApiResult.error("删除失败");
        } catch (Exception e) {
            return ApiResult.error("删除异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据API ID更新所有参数描述（先删除再新增）
     */
    @PutMapping("/api/{apiId}/updateAll")
    public ApiResult<List<ApiParamDescription>> updateAllParamDescriptionsByApiId(
            @PathVariable Long apiId, 
            @RequestBody UpdateFieldDescriptionsDto dto) {
        try {
            List<ApiParamDescription> result = apiParamDescriptionService.updateAllParamDescriptionsByApiId(apiId, dto);
            return ApiResult.success(result, "更新成功");
        } catch (Exception e) {
            return ApiResult.error("更新异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据ID获取参数描述
     */
    @GetMapping("/{id}")
    public ApiResult<ApiParamDescription> getParamDescription(@PathVariable Long id) {
        try {
            ApiParamDescription paramDescription = apiParamDescriptionService.getParamDescriptionById(id);
            return paramDescription != null ? ApiResult.success(paramDescription) : ApiResult.error("参数描述不存在");
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据API ID获取所有参数描述
     */
    @GetMapping("/api/{apiId}")
    public ApiResult<List<ApiParamDescription>> getParamDescriptionsByApiId(@PathVariable Long apiId) {
        try {
            List<ApiParamDescription> list = apiParamDescriptionService.getParamDescriptionsByApiId(apiId);
            return ApiResult.success(list);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 获取所有参数描述
     */
    @GetMapping
    public ApiResult<List<ApiParamDescription>> getAllParamDescriptions() {
        try {
            List<ApiParamDescription> list = apiParamDescriptionService.getAllParamDescriptions();
            return ApiResult.success(list);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
} 