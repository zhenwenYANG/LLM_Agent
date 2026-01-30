package com.llm.nlp.dto.integrity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * 语音助手平台设备列表响应
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class VoiceAssistantDeviceListResponse {
    private List<Device> data;
    private Pagination pagination;
    
    @lombok.Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Device {
        private Long id;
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
        @JsonProperty("ip_address")
        private String ipAddress;
        private String version;
        private String status;
        @JsonProperty("last_seen_at")
        private String lastSeenAt;
        @JsonProperty("bind_code")
        private String bindCode;
        @JsonProperty("is_activated")
        private Boolean isActivated;
        private String location;
        private String description;
        @JsonProperty("hardware_info")
        private Object hardwareInfo;
        private Object features;
        private Object settings;
        @JsonProperty("created_at")
        private String createdAt;
        @JsonProperty("updated_at")
        private String updatedAt;
    }
    
    @lombok.Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Pagination {
        private Integer limit;
        private Integer page;
        private Integer total;
    }
}

