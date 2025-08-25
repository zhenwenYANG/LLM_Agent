package com.llm.nlp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "wechat")
public class WeChatProperties {
    /** 微信后台配置的 Token */
    private String token;
    /** 安全模式需要的 EncodingAESKey (43 位) */
    private String encodingAESKey;
    /** 服务号的 AppID (安全模式必须) */
    private String appId;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getEncodingAESKey() { return encodingAESKey; }
    public void setEncodingAESKey(String encodingAESKey) { this.encodingAESKey = encodingAESKey; }

    public String getAppId() { return appId; }
    public void setAppId(String appId) { this.appId = appId; }
}
