package com.llm.nlp.dto.integrity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * 音色删除响应（第三方接口返回）
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VoiceAssistantVoiceDeleteResponse {
    private Object data;
    private Boolean success;
    private String message;
}
