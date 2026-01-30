package com.llm.nlp.dto.integrity;

import lombok.Data;

/**
 * 语音助手平台登录请求
 */
@Data
public class VoiceAssistantLoginRequest {
    private String username;
    private String password;
}

