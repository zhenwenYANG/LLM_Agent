package com.llm.nlp.dto.integrity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 设备绑定响应
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VoiceAssistantDeviceBindResponse {
    private Data data;
    private String message;
    private Boolean success;
    
    @lombok.Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Data {
        private Long id;
        @JsonProperty("created_at")
        private String createdAt;
        @JsonProperty("updated_at")
        private String updatedAt;
        @JsonProperty("deleted_at")
        private String deletedAt;
        @JsonProperty("user_id")
        private Long userId;
        @JsonProperty("device_id")
        private String deviceId;
        @JsonProperty("device_name")
        private String deviceName;
        @JsonProperty("device_type")
        private String deviceType;
        @JsonProperty("mac_address")
        private String macAddress;
        @JsonProperty("client_id")
        private String clientId;
        @JsonProperty("ip_address")
        private String ipAddress;
        private String version;
        private String status;
        @JsonProperty("last_seen_at")
        private String lastSeenAt;
        @JsonProperty("bind_code")
        private String bindCode;
        @JsonProperty("bind_code_expiry")
        private String bindCodeExpiry;
        @JsonProperty("is_activated")
        private Boolean isActivated;
        private String location;
        private String description;
        @JsonProperty("hardware_info")
        private Object hardwareInfo;
        private Object features;
        private Object settings;
        private User user;
    }
    
    @lombok.Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class User {
        private Long id;
        @JsonProperty("created_at")
        private String createdAt;
        @JsonProperty("updated_at")
        private String updatedAt;
        @JsonProperty("deleted_at")
        private String deletedAt;
        private String username;
        private String email;
        private String phone;
        private String nickname;
        private String avatar;
        private String role;
        private String status;
        @JsonProperty("last_login_at")
        private String lastLoginAt;
        private Object profile;
        private Object preferences;
        private Integer points;
        @JsonProperty("points_total")
        private Integer pointsTotal;
    }
}

