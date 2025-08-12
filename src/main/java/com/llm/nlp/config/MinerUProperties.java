package com.llm.nlp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * MinerU 第三方接口配置
 */
@Component
@ConfigurationProperties(prefix = "mineru")
public class MinerUProperties {

    /** 基础地址，如 https://llmapi.jszfti.com/minerU */
    private String baseUrl;

    /** 上传接口相对路径，如 /upload */
    private String uploadPath;

    /** 异步上传接口相对路径，如 /upload_async */
    private String uploadAsyncPath;

    /** 删除接口前缀，如 /delete_file/ */
    private String deletePathPrefix;

    /** 异步结果查询前缀，如 /get_async_result/ */
    private String getAsyncResultPrefix;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getUploadPath() {
        return uploadPath;
    }

    public void setUploadPath(String uploadPath) {
        this.uploadPath = uploadPath;
    }

    public String getUploadAsyncPath() {
        return uploadAsyncPath;
    }

    public void setUploadAsyncPath(String uploadAsyncPath) {
        this.uploadAsyncPath = uploadAsyncPath;
    }

    public String getDeletePathPrefix() {
        return deletePathPrefix;
    }

    public void setDeletePathPrefix(String deletePathPrefix) {
        this.deletePathPrefix = deletePathPrefix;
    }

    public String getGetAsyncResultPrefix() {
        return getAsyncResultPrefix;
    }

    public void setGetAsyncResultPrefix(String getAsyncResultPrefix) {
        this.getAsyncResultPrefix = getAsyncResultPrefix;
    }
}