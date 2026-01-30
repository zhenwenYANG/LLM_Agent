package com.llm.nlp.dto.integrity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 语音助手平台绑定码响应
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VoiceAssistantBindCodeResponse {
    private Data data;
    private String message;
    private String status;
    
    @lombok.Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Data {
        @JsonProperty("bind_code")
        private String bindCode;
        @JsonProperty("expires_at")
        private Long expiresAt;
        @JsonProperty("valid_for")
        private String validFor;
    }
}

