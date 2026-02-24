package com.llm.nlp.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 语音助手平台配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "voice-assistant")
public class VoiceAssistantProperties {
    /** 基础地址，如 http://36.134.37.53:3002 */
    private String baseUrl;
    
    /** 登录用户名 */
    private String username;
    
    /** 登录密码 */
    private String password;
    
    /** 登录接口路径，默认 /api/v1/auth/login */
    private String loginPath = "/api/v1/auth/login";
    
    /** 生成绑定码接口路径，默认 /api/v1/bind-codes/generate */
    private String generateBindCodePath = "/api/v1/bind-codes/generate";
    
    /** 设备列表接口路径，默认 /api/v1/devices */
    private String deviceListPath = "/api/v1/devices";
    
    /** 设备绑定服务基础地址，如 http://36.134.37.53:8800 */
    private String bindBaseUrl;
    
    /** 设备绑定接口路径，默认 /api/devices/bind */
    private String bindPath = "/api/devices/bind";
    
    /** 设备解绑接口路径模板，默认 /api/devices/{deviceId}/unbind */
    private String unbindPathTemplate = "/api/devices/{deviceId}/unbind";
    
    /** 音色列表接口路径（bindBaseUrl下），默认 /api/voices */
    private String voicesPath = "/api/voices";
    
    /** 超时时间（毫秒），默认 10000 */
    private int timeoutMs = 10000;
}

