package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.ProviderDto;
import com.llm.nlp.entity.integrity.Provider;
import com.llm.nlp.service.integrity.ProviderService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/integrity/provider")
public class ProviderController {

    @Resource
    private ProviderService providerService;

    @GetMapping("/list")
    public ApiResult<List<Provider>> getAllProviders(@RequestParam(required = false) String name) {
        return ApiResult.success(providerService.getAllProviders(name));
    }

    @GetMapping("/{id}")
    public ApiResult<Provider> getProviderById(@PathVariable Long id) {
        return ApiResult.success(providerService.getProviderById(id));
    }

    @PostMapping
    public ApiResult<Boolean> addProvider(@RequestBody ProviderDto providerDto) {
        return ApiResult.success(providerService.addProvider(providerDto));
    }

    @PutMapping
    public ApiResult<Boolean> updateProvider(@RequestBody ProviderDto providerDto) {
        return ApiResult.success(providerService.updateProvider(providerDto));
    }

    @DeleteMapping("/{id}")
    public ApiResult<Map<String, Object>> deleteProvider(@PathVariable Long id) {
        Map<String, Object> result = providerService.deleteProvider(id);
        if ((Boolean) result.get("success")) {
            return ApiResult.success(result);
        } else {
            return ApiResult.error((String) result.get("message"));
        }
    }
} 