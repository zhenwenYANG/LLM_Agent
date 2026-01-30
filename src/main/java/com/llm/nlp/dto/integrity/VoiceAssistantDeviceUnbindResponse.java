package com.llm.nlp.dto.integrity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 设备解绑响应
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VoiceAssistantDeviceUnbindResponse {
    private Data data;
    private String message;
    private Boolean success;
    
    @lombok.Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Data {
        @JsonProperty("device_id")
        private String deviceId;
        @JsonProperty("device_name")
        private String deviceName;
        @JsonProperty("unbound_at")
        private String unboundAt;
    }
}

