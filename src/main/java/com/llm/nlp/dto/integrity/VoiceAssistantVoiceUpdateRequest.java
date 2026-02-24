package com.llm.nlp.dto.integrity;

import lombok.Data;

/**
 * 音色修改请求（前端入参）
 * 其余字段使用默认值：provider=doubao, gender=male, language=zh-CN, is_enabled=true, is_premium=false
 */
@Data
public class VoiceAssistantVoiceUpdateRequest {
    /** 显示名称 */
    private String voiceName;
    /** 音色实例名 */
    private String voiceType;
}
