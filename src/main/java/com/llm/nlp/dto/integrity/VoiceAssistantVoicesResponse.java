package com.llm.nlp.dto.integrity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * 语音助手第三方音色列表响应
 * 封装 http://36.134.37.53:8800/api/voices 接口
 * 结构: { "data": { "page", "page_size", "total", "voices": [...] }, "success": true }
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VoiceAssistantVoicesResponse {
    private VoiceData data;
    private Boolean success;

    /**
     * 获取音色列表
     */
    public List<Voice> getVoiceList() {
        return data != null && data.getVoices() != null ? data.getVoices() : List.of();
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class VoiceData {
        private Integer page;
        @JsonProperty("page_size")
        private Integer pageSize;
        private Integer total;
        private List<Voice> voices;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Voice {
        private Integer id;
        @JsonProperty("voice_id")
        private String voiceId;
        @JsonProperty("voice_name")
        private String voiceName;
        @JsonProperty("display_name")
        private String displayName;
        private String gender;
        @JsonProperty("age_group")
        private String ageGroup;
        private String language;
        @JsonProperty("voice_style")
        private String voiceStyle;
        private String description;
        private String provider;
        @JsonProperty("is_premium")
        private Boolean isPremium;
        @JsonProperty("is_active")
        private Boolean isActive;
        @JsonProperty("audio_sample_url")
        private String audioSampleUrl;
        private List<String> tags;
        @JsonProperty("created_at")
        private String createdAt;
        @JsonProperty("updated_at")
        private String updatedAt;
    }
}
