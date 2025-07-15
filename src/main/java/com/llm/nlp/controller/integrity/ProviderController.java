package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.ProviderDto;
import com.llm.nlp.entity.integrity.Provider;
import com.llm.nlp.service.integrity.ProviderService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/integrity/provider")
public class ProviderController {
    
    private final ProviderService providerService;
    
    public ProviderController(ProviderService providerService) {
        this.providerService = providerService;
    }
    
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
    public ApiResult<Boolean> deleteProvider(@PathVariable Long id) {
        return ApiResult.success(providerService.deleteProvider(id));
    }
} 