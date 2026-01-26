package com.llm.nlp.dto.integrity;

import lombok.Data;

/**
 * APK版本管理DTO
 */
@Data
public class VoiceApkVersionDto {
    /**
     * 主键ID（更新时需要）
     */
    private Long id;
    
    /**
     * 版本名称，如2.1.1
     */
    private String versionName;
    
    /**
     * 版本号，如211
     */
    private Integer versionCode;
    
    /**
     * wgt包下载地址
     */
    private String wgtUrl;
    
    /**
     * apk包下载地址
     */
    private String apkUrl;
    
    /**
     * 是否重大更新：0-否，1-是
     */
    private Integer isMajorUpdate;
    
    /**
     * 原生插件版本
     */
    private String nativePluginVersion;
    
    /**
     * 是否强制更新：0-否，1-是
     */
    private Integer forceUpdate;
    
    /**
     * 更新日志
     */
    private String updateLog;
}

