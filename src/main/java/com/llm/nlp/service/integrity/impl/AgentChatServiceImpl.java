package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.entity.integrity.CsAgentModelConfig;
import com.llm.nlp.entity.integrity.ProviderModel;
import com.llm.nlp.entity.integrity.Provider;
import com.llm.nlp.mapper.integrity.CsAgentModelConfigMapper;
import com.llm.nlp.mapper.integrity.ProviderModelMapper;
import com.llm.nlp.service.integrity.AgentChatService;
import com.llm.nlp.service.integrity.GeneralModelService;
import com.llm.nlp.service.integrity.ProviderService;
import com.llm.nlp.util.AESUtil;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AgentChatServiceImpl implements AgentChatService {

    @Resource
    private CsAgentModelConfigMapper agentModelConfigMapper;

    @Resource
    private ProviderModelMapper providerModelMapper;

    @Resource
    private ProviderService providerService;

    @Resource
    private GeneralModelService generalModelService;

    @Override
    public String chat(String agentId, String message) {
        if (agentId == null || !StringUtils.hasText(message)) {
            throw new IllegalArgumentException("agentId 和 message 不能为空");
        }

        String decrypt = AESUtil.decrypt(agentId);
        // 1. 查询智能体绑定的模型配置
        CsAgentModelConfig config = agentModelConfigMapper.selectByAgentId(Long.parseLong(decrypt));
        if (config == null || config.getModelId() == null) {
            throw new RuntimeException("未为该智能体配置模型");
        }

        // 2. 查询模型信息
        ProviderModel model = providerModelMapper.selectById(config.getModelId());
        if (model == null) {
            throw new RuntimeException("未找到模型信息");
        }

        // 3. 查询服务商信息
        Provider provider = providerService.getProviderById(model.getProviderId());
        if (provider == null) {
            throw new RuntimeException("未找到模型所属服务商");
        }

        // 4. 根据服务商类型调用通用模型服务
        // 目前 GeneralModelService 主要处理 summary/translate，可扩展添加 chat 类型。
        // 这里暂时直接调用 handleTask("chat", ...)
        try {
            return generalModelService.handleTask("chat", message, null);
        } catch (Exception e) {
            throw new RuntimeException("调用模型失败: " + e.getMessage(), e);
        }
    }
}
