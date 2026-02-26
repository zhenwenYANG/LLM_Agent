package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.LocalOpenaiModelDto;
import com.llm.nlp.dto.integrity.VoiceAssistantLoginRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantModelAddRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantModelsResponse;
import com.llm.nlp.mapper.integrity.ProviderModelMapper;
import com.llm.nlp.service.integrity.VoiceAssistantService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 语音助手模型同步定时任务
 * 将本系统数据库中 type=openai 的模型与第三方模型配置进行比较，
 * 若本系统有而第三方没有（或 api_key、url、model_name 不完全一致），则同步新增到第三方
 */
@Slf4j
@Component
public class VoiceAssistantModelSyncScheduler {

    @Resource
    private VoiceAssistantService voiceAssistantService;

    @Resource
    private ProviderModelMapper providerModelMapper;

    @Resource
    private com.llm.nlp.config.VoiceAssistantProperties voiceAssistantProperties;

    /**
     * 每5分钟执行一次模型同步
     */
    @Scheduled(fixedDelay = 300000)
    public void syncModelsToThirdParty() {
        try {
            // 1. 获取本地 openai 模型
            List<LocalOpenaiModelDto> localModels = providerModelMapper.selectOpenaiModels();
            if (localModels == null || localModels.isEmpty()) {
                log.debug("本地无 type=openai 的模型，跳过同步");
                return;
            }

            // 2. 登录获取 token
            VoiceAssistantLoginRequest loginRequest = new VoiceAssistantLoginRequest();
            loginRequest.setUsername(voiceAssistantProperties.getUsername());
            loginRequest.setPassword(voiceAssistantProperties.getPassword());

            var loginResponse = voiceAssistantService.login(loginRequest);
            if (loginResponse == null || loginResponse.getData() == null || loginResponse.getData().getToken() == null) {
                log.error("模型同步失败: 登录获取 token 失败");
                return;
            }
            String token = loginResponse.getData().getToken();

            // 3. 获取第三方模型配置
            VoiceAssistantModelsResponse modelsResponse = voiceAssistantService.getModels(token);
            if (modelsResponse == null || modelsResponse.getData() == null || modelsResponse.getData().getLlm() == null) {
                log.warn("模型同步: 第三方返回的 llm 配置为空");
                return;
            }

            List<VoiceAssistantModelsResponse.LlmModel> thirdPartyLlms = modelsResponse.getData().getLlm().stream()
                    .filter(m -> "openai".equalsIgnoreCase(m.getProvider()))
                    .collect(Collectors.toList());

            // 4. 遍历本地模型，检查是否需要新增
            int addedCount = 0;
            for (LocalOpenaiModelDto local : localModels) {
                if (local.getModelId() == null || local.getModelId().isEmpty()) {
                    log.warn("跳过 model_id 为空的本地模型: group={}", local.getGroup());
                    continue;
                }

                boolean exists = thirdPartyLlms.stream().anyMatch(tp -> configMatches(local, tp));
                if (!exists) {
                    try {
                        addModelToThirdParty(token, local);
                        addedCount++;
                        // 新增成功后加入列表，避免同一轮中重复判断
                        thirdPartyLlms.add(buildFakeLlmModel(local));
                    } catch (Exception e) {
                        log.error("同步模型到第三方失败: modelId={}, modelName={}", local.getModelId(), local.getModelName(), e);
                    }
                }
            }

            if (addedCount > 0) {
                log.info("模型同步完成: 本次新增 {} 个模型到第三方", addedCount);
            }
        } catch (Exception e) {
            log.error("模型同步定时任务执行失败", e);
        }
    }

    /**
     * 判断本地模型与第三方模型配置是否一致（api_key、url、model_name）
     */
    private boolean configMatches(LocalOpenaiModelDto local, VoiceAssistantModelsResponse.LlmModel thirdParty) {
        if (thirdParty.getConfig() == null) {
            return false;
        }
        VoiceAssistantModelsResponse.Config config = thirdParty.getConfig();
        return Objects.equals(nullToEmpty(local.getApiKey()), nullToEmpty(config.getApiKey()))
                && Objects.equals(nullToEmpty(local.getApiHost()), nullToEmpty(config.getUrl()))
                && Objects.equals(nullToEmpty(local.getModelName()), nullToEmpty(config.getModelName()));
    }

    private String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    /**
     * 构建虚拟的第三方模型对象（用于新增后加入列表，避免重复添加）
     */
    private VoiceAssistantModelsResponse.LlmModel buildFakeLlmModel(LocalOpenaiModelDto local) {
        VoiceAssistantModelsResponse.LlmModel m = new VoiceAssistantModelsResponse.LlmModel();
        m.setId(local.getModelId());
        VoiceAssistantModelsResponse.Config c = new VoiceAssistantModelsResponse.Config();
        c.setUrl(local.getApiHost());
        c.setApiKey(local.getApiKey());
        c.setModelName(local.getModelName());
        m.setConfig(c);
        return m;
    }

    private void addModelToThirdParty(String token, LocalOpenaiModelDto local) {
        String url = local.getApiHost();
        if (url != null && !url.isEmpty()) {
            url = url.replaceAll("/+$", "");
            if (!url.endsWith("/v1")) {
                url = url + "/v1";
            }
        }
        VoiceAssistantModelAddRequest request = VoiceAssistantModelAddRequest.builder()
                .type("llm")
                .id(local.getModelId())
                .displayName(Optional.ofNullable(local.getModelName()).orElse(local.getModelId()))
                .provider("openai")
                .isEnabled(false)
                .config(VoiceAssistantModelAddRequest.Config.builder()
                        .type("openai")
                        .url(url)
                        .apiKey(local.getApiKey())
                        .modelName(local.getModelName())
                        .temperature(0.7)
                        .maxTokens(4096)
                        .topP(0.9)
                        .build())
                .build();
        voiceAssistantService.addLlmModel(token, request);
    }
}
