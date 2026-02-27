package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.VoiceAssistantBindCodeResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantDeviceBindRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantDeviceBindResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantDeviceListResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantDeviceUnbindResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantVoiceCreateRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantVoiceCreateResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantVoiceDeleteResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantVoiceUpdateRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantVoicesResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantLoginRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantLoginResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantModelAddRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantModelsResponse;

/**
 * 语音助手平台服务接口
 */
public interface VoiceAssistantService {
    /**
     * 登录并获取token
     * @param request 登录请求
     * @return 登录响应，包含token
     */
    VoiceAssistantLoginResponse login(VoiceAssistantLoginRequest request);
    
    /**
     * 生成绑定码
     * @param token 认证token
     * @param deviceMac 设备MAC地址
     * @return 绑定码响应
     */
    VoiceAssistantBindCodeResponse generateBindCode(String token, String deviceMac);
    
    /**
     * 查询设备列表
     * @param token 认证token
     * @param page 页码
     * @param limit 每页数量
     * @param search 搜索关键词
     * @return 设备列表响应
     */
    VoiceAssistantDeviceListResponse getDeviceList(String token, Integer page, Integer limit, String search);
    
    /**
     * 绑定设备
     * @param token 认证token
     * @param request 绑定请求
     * @return 绑定响应
     */
    VoiceAssistantDeviceBindResponse bindDevice(String token, VoiceAssistantDeviceBindRequest request);
    
    /**
     * 解绑设备
     * @param token 认证token
     * @param deviceId 设备ID
     * @return 解绑响应
     */
    VoiceAssistantDeviceUnbindResponse unbindDevice(String token, Long deviceId);

    /**
     * 获取第三方音色列表
     * @param token 认证token
     * @return 音色列表响应
     */
    VoiceAssistantVoicesResponse getVoices(String token);

    /**
     * 新增音色
     * @param token 认证token
     * @param request 音色新增请求（voice_id、voice_name、voice_type、gender，其余默认）
     * @return 新增响应
     */
    VoiceAssistantVoiceCreateResponse createVoice(String token, VoiceAssistantVoiceCreateRequest request);

    /**
     * 删除音色
     * @param token 认证token
     * @param voiceId 音色ID
     * @return 删除响应
     */
    VoiceAssistantVoiceDeleteResponse deleteVoice(String token, Long voiceId);

    /**
     * 修改音色
     * @param token 认证token
     * @param voiceId 音色ID
     * @param request voice_name、voice_type，其余默认
     */
    void updateVoice(String token, Long voiceId, VoiceAssistantVoiceUpdateRequest request);

    /**
     * 获取第三方模型配置（GET /api/models）
     * @param token 认证token
     * @return 模型配置响应，包含 asr、llm、tts 等
     */
    VoiceAssistantModelsResponse getModels(String token);

    /**
     * 向第三方新增 LLM 模型（POST /api/models）
     * @param token 认证token
     * @param request 新增请求
     */
    void addLlmModel(String token, VoiceAssistantModelAddRequest request);

    /**
     * 获取第三方平台智能体列表（GET /api/agents），用于判断是否已存在同名智能体
     * @param token 认证token
     * @return 第三方已有智能体名称集合
     */
    java.util.Set<String> getAgentNamesFromThirdParty(String token);

    /**
     * 推送智能体到第三方平台（POST /api/agents）
     * @param token 认证token
     * @param requestBody 智能体请求体
     */
    void pushAgent(String token, java.util.Map<String, Object> requestBody);
}

