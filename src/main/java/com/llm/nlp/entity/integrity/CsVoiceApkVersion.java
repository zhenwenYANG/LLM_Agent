package com.llm.nlp.entity.integrity;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * APK版本管理实体类
 */
@Data
public class CsVoiceApkVersion {
    /**
     * 主键ID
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
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
    
    /**
     * 更新时间
     */
    private LocalDateTime updateTime;
    
    /**
     * 逻辑删除：0-未删除，1-已删除
     */
    private Integer isDeleted;
}

