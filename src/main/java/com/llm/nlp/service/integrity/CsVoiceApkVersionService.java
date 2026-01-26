package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.VoiceApkVersionDto;
import com.llm.nlp.entity.integrity.CsVoiceApkVersion;

import java.util.List;

/**
 * APK版本管理服务接口
 */
public interface CsVoiceApkVersionService {
    /**
     * 查询所有版本列表
     */
    List<CsVoiceApkVersion> getAllVersions(String versionName);
    
    /**
     * 根据ID查询版本
     */
    CsVoiceApkVersion getVersionById(Long id);
    
    /**
     * 查询最新版本
     */
    CsVoiceApkVersion getLatestVersion();
    
    /**
     * 新增版本
     */
    boolean addVersion(VoiceApkVersionDto dto);
    
    /**
     * 更新版本
     */
    boolean updateVersion(VoiceApkVersionDto dto);
    
    /**
     * 删除版本（逻辑删除）
     */
    boolean deleteVersion(Long id);
}

