package com.llm.nlp.dto.integrity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * 第三方模型配置接口响应 GET /api/models
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VoiceAssistantModelsResponse {
    private DataWrapper data;
    private Boolean success;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DataWrapper {
        private List<LlmModel> llm;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LlmModel {
        private String id;
        @JsonProperty("display_name")
        private String displayName;
        private String provider;
        private Config config;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Config {
        private String url;
        @JsonProperty("api_key")
        private String apiKey;
        @JsonProperty("model_name")
        private String modelName;
    }
}
