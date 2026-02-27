package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.config.VoiceAssistantProperties;
import com.llm.nlp.dto.integrity.VoiceAssistantLoginRequest;
import com.llm.nlp.entity.integrity.CsAgent;
import com.llm.nlp.entity.integrity.CsAgentModelConfig;
import com.llm.nlp.entity.integrity.CsAgentVoiceDevice;
import com.llm.nlp.mapper.integrity.AgentTemplateMapper;
import com.llm.nlp.mapper.integrity.CsAgentMapper;
import com.llm.nlp.mapper.integrity.CsAgentModelConfigMapper;
import com.llm.nlp.mapper.integrity.CsAgentVoiceDeviceMapper;
import com.llm.nlp.service.integrity.VoiceAssistantService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.*;


/**
 * 智能体同步到语音助手平台定时任务
 * 将绑定了语音设备和音色的智能体推送到第三方平台 http://36.134.37.53:8800/api/agents
 */
@Slf4j
@Component
public class AgentSyncToVoiceAssistantScheduler {

    private static final String DEFAULT_MODEL_ID = "qwen3-vl-8b";
    private static final int DEFAULT_TEMPLATE_ID = 7;

    @Resource
    private VoiceAssistantService voiceAssistantService;

    @Resource
    private VoiceAssistantProperties voiceAssistantProperties;

    @Resource
    private CsAgentVoiceDeviceMapper csAgentVoiceDeviceMapper;

    @Resource
    private CsAgentMapper csAgentMapper;

    @Resource
    private CsAgentModelConfigMapper csAgentModelConfigMapper;

    @Resource
    private AgentTemplateMapper agentTemplateMapper;

    /**
     * 每5分钟执行一次，将绑定了语音设备和音色的智能体推送到第三方平台
     */
    @Scheduled(fixedDelay = 300000)
    public void syncAgentsToVoiceAssistant() {
        try {
            List<CsAgentVoiceDevice> bindings = csAgentVoiceDeviceMapper.selectAllWithDeviceAndVoice();
            if (bindings == null || bindings.isEmpty()) {
                log.debug("无绑定了设备和音色的智能体，跳过同步");
                return;
            }

            VoiceAssistantLoginRequest loginRequest = new VoiceAssistantLoginRequest();
            loginRequest.setUsername(voiceAssistantProperties.getUsername());
            loginRequest.setPassword(voiceAssistantProperties.getPassword());

            var loginResponse = voiceAssistantService.login(loginRequest);
            if (loginResponse == null || loginResponse.getData() == null || loginResponse.getData().getToken() == null) {
                log.error("智能体同步失败: 登录获取 token 失败");
                return;
            }
            String token = loginResponse.getData().getToken();

            // 获取第三方已有智能体名称，避免重复推送
            Set<String> existingNames = voiceAssistantService.getAgentNamesFromThirdParty(token);

            int successCount = 0;
            for (CsAgentVoiceDevice binding : bindings) {
                try {
                    CsAgent agent = csAgentMapper.selectById(binding.getAgentId());
                    if (agent == null) {
                        log.warn("智能体不存在，跳过: agentId={}", binding.getAgentId());
                        continue;
                    }

                    String agentName = agent.getName() != null ? agent.getName().trim() : "未命名智能体";
                    if (existingNames.contains(agentName)) {
                        log.debug("智能体已存在于第三方，跳过: name={}", agentName);
                        continue;
                    }

                    Map<String, Object> requestBody = buildAgentRequestBody(agent, binding);
                    voiceAssistantService.pushAgent(token, requestBody);
                    existingNames.add(agentName); // 本次推送成功后加入集合，避免同轮重复
                    successCount++;
                } catch (Exception e) {
                    log.error("推送智能体到第三方失败: agentId={}, name={}", binding.getAgentId(), 
                            agentNameSafe(binding.getAgentId()), e);
                }
            }

            if (successCount > 0) {
                log.info("智能体同步完成: 本次成功推送 {} 个智能体到第三方", successCount);
            }
        } catch (Exception e) {
            log.error("智能体同步定时任务执行失败", e);
        }
    }

    private Map<String, Object> buildAgentRequestBody(CsAgent agent, CsAgentVoiceDevice binding) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", agent.getName() != null ? agent.getName() : "未命名智能体");
        body.put("description", agent.getDescription() != null ? agent.getDescription() : "");
        body.put("template_id", resolveTemplateId(agent.getId()));
        body.put("system_prompt", agent.getPrompt() != null ? agent.getPrompt() : "");
        body.put("deep_prompt", "");
        body.put("temperature", 1);
        body.put("max_tokens", 3500);
        body.put("top_p", 1);

        // configuration.voice
        Map<String, Object> voice = new LinkedHashMap<>();
        voice.put("voice_id", binding.getVoiceId());
        Map<String, Object> configuration = new LinkedHashMap<>();
        configuration.put("voice", voice);

        // configuration.llm
        String modelId = resolveModelId(agent.getId());
        Map<String, Object> llm = new LinkedHashMap<>();
        llm.put("model_id", modelId);
        configuration.put("llm", llm);
        body.put("configuration", configuration);

        // device_bindings
        List<Map<String, Object>> deviceBindings = new ArrayList<>();
        Map<String, Object> bindingItem = new LinkedHashMap<>();
        bindingItem.put("device_id", binding.getDeviceId());
        bindingItem.put("is_primary", true);
        bindingItem.put("binding_name", "主设备");
        bindingItem.put("client_id", "");
        deviceBindings.add(bindingItem);
        body.put("device_bindings", deviceBindings);

        body.put("device_id", binding.getDeviceId());
        body.put("client_id", "");

        Map<String, Object> externalMcpConfig = new LinkedHashMap<>();
        externalMcpConfig.put("enable_external_tools", false);
        body.put("external_mcp_config", externalMcpConfig);

        return body;
    }

    private int resolveTemplateId(Long agentId) {
        List<Long> templateIds = agentTemplateMapper.selectTemplateIdsByAgentId(agentId);
        if (templateIds != null && !templateIds.isEmpty()) {
            return templateIds.get(0).intValue();
        }
        return DEFAULT_TEMPLATE_ID;
    }

    private String resolveModelId(Long agentId) {
        CsAgentModelConfig config = csAgentModelConfigMapper.selectByAgentId(agentId);
        if (config != null && config.getModel() != null && !config.getModel().isBlank()) {
            return config.getModel();
        }
        return DEFAULT_MODEL_ID;
    }

    private String agentNameSafe(Long agentId) {
        try {
            CsAgent a = csAgentMapper.selectById(agentId);
            return a != null && a.getName() != null ? a.getName() : String.valueOf(agentId);
        } catch (Exception e) {
            return String.valueOf(agentId);
        }
    }
}
