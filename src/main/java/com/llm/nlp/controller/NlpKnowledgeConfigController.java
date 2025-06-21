package com.llm.nlp.controller;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.entity.NlpKnowledgeConfig;
import com.llm.nlp.service.NlpKnowledgeConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/knowledge-config")
public class NlpKnowledgeConfigController {

    @Autowired
    private NlpKnowledgeConfigService nlpKnowledgeConfigService;

    /**
     * 获取知识配置
     * @return 知识配置数据，其中key字段已解密
     */
    @GetMapping
    public ApiResult<NlpKnowledgeConfig> getKnowledgeConfig() {
        NlpKnowledgeConfig config = nlpKnowledgeConfigService.getKnowledgeConfig();
        if (config != null) {
            return ApiResult.success(config, "获取知识配置成功");
        } else {
            return ApiResult.error(404, "未找到知识配置数据");
        }
    }
} 