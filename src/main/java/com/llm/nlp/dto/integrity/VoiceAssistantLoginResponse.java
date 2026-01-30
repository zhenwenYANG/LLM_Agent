package com.llm.nlp.dto.integrity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 语音助手平台登录响应
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VoiceAssistantLoginResponse {
    private Data data;
    private String message;
    private String status;
    
    @lombok.Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Data {
        private User user;
        private String token;
        @JsonProperty("expires_at")
        private Long expiresAt;
    }
    
    @lombok.Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class User {
        private Long id;
        private String username;
        private String email;
        private String nickname;
        private String avatar;
        private String role;
        private String status;
        @JsonProperty("last_login_at")
        private String lastLoginAt;
        private Quota quota;
    }
    
    @lombok.Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Quota {
        private Long id;
        @JsonProperty("created_at")
        private String createdAt;
        @JsonProperty("updated_at")
        private String updatedAt;
        @JsonProperty("deleted_at")
        private String deletedAt;
        @JsonProperty("user_id")
        private Long userId;
        @JsonProperty("quota_type")
        private String quotaType;
        @JsonProperty("api_calls_limit")
        private Long apiCallsLimit;
        @JsonProperty("api_calls_used")
        private Long apiCallsUsed;
        @JsonProperty("tokens_limit")
        private Long tokensLimit;
        @JsonProperty("tokens_used")
        private Long tokensUsed;
        @JsonProperty("storage_limit")
        private Long storageLimit;
        @JsonProperty("storage_used")
        private Long storageUsed;
        @JsonProperty("devices_limit")
        private Long devicesLimit;
        @JsonProperty("devices_used")
        private Long devicesUsed;
        @JsonProperty("period_start")
        private String periodStart;
        @JsonProperty("period_end")
        private String periodEnd;
        @JsonProperty("is_active")
        private Boolean isActive;
        @JsonProperty("last_reset_at")
        private String lastResetAt;
        @JsonProperty("next_reset_at")
        private String nextResetAt;
        private User user;
    }
}

