package com.llm.nlp.dto.integrity;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

/**
 * 第三方模型新增请求 POST /api/models
 */
@Data
@Builder
public class VoiceAssistantModelAddRequest {
    private String type;
    private String id;
    @JsonProperty("display_name")
    private String displayName;
    private String provider;
    @JsonProperty("is_enabled")
    private Boolean isEnabled;
    private Config config;

    @Data
    @Builder
    public static class Config {
        private String type;
        private String url;
        @JsonProperty("api_key")
        private String apiKey;
        @JsonProperty("model_name")
        private String modelName;
        private Double temperature;
        @JsonProperty("max_tokens")
        private Integer maxTokens;
        @JsonProperty("top_p")
        private Double topP;
    }
}
