package com.llm.nlp.dto.integrity;

import lombok.Data;

/**
 * 音色新增请求（前端入参）
 * 封装为第三方接口所需格式，其余字段使用默认值
 */
@Data
public class VoiceAssistantVoiceCreateRequest {
    /** 音色id */
    private String voiceId;
    /** 显示名称 */
    private String voiceName;
    /** 音色实例名 */
    private String voiceType;
    /** 性别：male/female 等 */
    private String gender;
}
