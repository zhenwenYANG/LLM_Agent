package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsVoiceApkVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * APK版本管理Mapper
 */
@Mapper
public interface CsVoiceApkVersionMapper {
    /**
     * 查询所有版本（支持按版本名称搜索）
     */
    List<CsVoiceApkVersion> selectAll(@Param("versionName") String versionName);
    
    /**
     * 根据ID查询版本
     */
    CsVoiceApkVersion selectById(Long id);
    
    /**
     * 查询最新版本
     */
    CsVoiceApkVersion selectLatestVersion();
    
    /**
     * 检查版本名称是否存在
     */
    Integer checkVersionNameExists(@Param("versionName") String versionName, @Param("id") Long id);
    
    /**
     * 检查版本号是否存在
     */
    Integer checkVersionCodeExists(@Param("versionCode") Integer versionCode, @Param("id") Long id);
    
    /**
     * 新增版本
     */
    int insert(CsVoiceApkVersion version);
    
    /**
     * 更新版本
     */
    int update(CsVoiceApkVersion version);
    
    /**
     * 逻辑删除版本
     */
    int deleteById(Long id);
    
    /**
     * 物理删除版本
     */
    int physicalDeleteById(Long id);
}

