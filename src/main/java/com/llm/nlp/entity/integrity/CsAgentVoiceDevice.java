package com.llm.nlp.entity.integrity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 智能体语音设备绑定实体
 */
@Data
public class CsAgentVoiceDevice {
    private Long id;
    private Long agentId;
    private String deviceId;
    private String deviceName;
    private String voiceId;
    private String voiceName;
    private LocalDateTime createTime;
}
