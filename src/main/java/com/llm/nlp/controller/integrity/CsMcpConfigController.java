package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.entity.integrity.CsMcpConfig;
import com.llm.nlp.service.integrity.CsMcpConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/integrity/mcp/config")
public class CsMcpConfigController {

    @Autowired
    private CsMcpConfigService csMcpConfigService;

    @GetMapping
    public ApiResult<CsMcpConfig> getConfig() {
        return ApiResult.success(csMcpConfigService.getConfig());
    }

    @PutMapping
    public ApiResult<CsMcpConfig> saveOrUpdateConfig(@RequestBody String config) {
        csMcpConfigService.saveOrUpdate(config);
        return ApiResult.success(csMcpConfigService.getConfig());
    }
} 