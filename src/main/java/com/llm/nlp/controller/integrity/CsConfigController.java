package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.CsConfigRequest;
import com.llm.nlp.entity.integrity.CsConfig;
import com.llm.nlp.service.integrity.CsConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/integrity/config")
public class CsConfigController {

    @Autowired
    private CsConfigService csConfigService;

    @GetMapping
    public ApiResult<CsConfig> getConfig() {
        return ApiResult.success(csConfigService.getConfig());
    }

    @PutMapping
    public ApiResult<CsConfig> updateConfig(@RequestBody CsConfigRequest request) {
        csConfigService.updateConfig(request.getConfig(), request.getIntelligentRouting());
        return ApiResult.success(csConfigService.getConfig());
    }
} 