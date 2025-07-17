package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.entity.integrity.CsAgentModelConfig;
import com.llm.nlp.service.integrity.CsAgentModelConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 智能体模型配置管理
 */
@RestController
@RequestMapping("/api/integrity/agent/model/config")
@RequiredArgsConstructor
public class CsAgentModelConfigController {
    
    private final CsAgentModelConfigService configService;

    @PostMapping("/save")
    public ApiResult<Boolean> saveOrUpdate(@RequestBody @Validated CsAgentModelConfig config) {
        configService.saveOrUpdate(config);
        return ApiResult.success(true);
    }

    @GetMapping("/get/{agentId}")
    public ApiResult<CsAgentModelConfig> getByAgentId(@PathVariable("agentId") Long agentId) {
        return ApiResult.success(configService.getByAgentId(agentId));
    }
} 