package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.ModelDto;
import com.llm.nlp.dto.integrity.ProviderModelDto;
import com.llm.nlp.entity.integrity.ProviderModel;
import com.llm.nlp.service.integrity.ProviderModelService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/integrity/provider-model")
public class ProviderModelController {
    
    private final ProviderModelService providerModelService;
    
    public ProviderModelController(ProviderModelService providerModelService) {
        this.providerModelService = providerModelService;
    }
    
    @GetMapping("/list/{providerId}")
    public ApiResult<List<ProviderModel>> getProviderModels(@PathVariable Long providerId) {
        try {
            return ApiResult.success(providerModelService.getProviderModels(providerId));
        } catch (Exception e) {
            return ApiResult.error("获取服务商模型列表失败：" + e.getMessage());
        }
    }
    
    @PostMapping
    public ApiResult<Boolean> addProviderModel(@RequestBody ProviderModelDto providerModelDto) {
        try {
            boolean result = providerModelService.addProviderModel(providerModelDto);
            return result ? ApiResult.success(true, "添加模型成功") : ApiResult.error("添加模型失败");
        } catch (RuntimeException e) {
            return ApiResult.error(e.getMessage());
        } catch (Exception e) {
            return ApiResult.error("添加模型失败：" + e.getMessage());
        }
    }
    
    @DeleteMapping("/{id}")
    public ApiResult<Boolean> deleteProviderModel(@PathVariable Long id) {
        try {
            boolean result = providerModelService.deleteProviderModel(id);
            return result ? ApiResult.success(true, "删除模型成功") : ApiResult.error("删除模型失败");
        } catch (Exception e) {
            return ApiResult.error("删除模型失败：" + e.getMessage());
        }
    }

    @PutMapping
    public ApiResult<Boolean> updateProviderModel(@RequestBody ProviderModelDto providerModelDto) {
        try {
            boolean result = providerModelService.updateProviderModel(providerModelDto);
            return result ? ApiResult.success(true, "更新模型成功") : ApiResult.error("更新模型失败");
        } catch (Exception e) {
            return ApiResult.error("更新模型失败：" + e.getMessage());
        }
    }

    @GetMapping("/getModelList")
    public ApiResult<List<ModelDto>> getModelList() {
        try {
            return ApiResult.success(providerModelService.getModelList());
        } catch (Exception e) {
            return ApiResult.error("获取模型列表失败：" + e.getMessage());
        }
    }
} 