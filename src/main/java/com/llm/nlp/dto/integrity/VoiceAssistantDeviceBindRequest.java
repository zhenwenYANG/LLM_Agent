package com.llm.nlp.dto.integrity;

import lombok.Data;

/**
 * 设备绑定请求
 */
@Data
public class VoiceAssistantDeviceBindRequest {
    private String bindCode;
    private String deviceName;
}

