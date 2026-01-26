package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.VoiceApkVersionDto;
import com.llm.nlp.entity.integrity.CsVoiceApkVersion;
import com.llm.nlp.mapper.integrity.CsVoiceApkVersionMapper;
import com.llm.nlp.service.integrity.CsVoiceApkVersionService;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * APK版本管理服务实现
 */
@Service
public class CsVoiceApkVersionServiceImpl implements CsVoiceApkVersionService {

    @Resource
    private CsVoiceApkVersionMapper versionMapper;

    @Override
    public List<CsVoiceApkVersion> getAllVersions(String versionName) {
        return versionMapper.selectAll(versionName);
    }

    @Override
    public CsVoiceApkVersion getVersionById(Long id) {
        if (id == null) {
            return null;
        }
        return versionMapper.selectById(id);
    }

    @Override
    public CsVoiceApkVersion getLatestVersion() {
        return versionMapper.selectLatestVersion();
    }

    @Override
    @Transactional
    public boolean addVersion(VoiceApkVersionDto dto) {
        if (dto == null || dto.getVersionName() == null || dto.getVersionCode() == null) {
            throw new RuntimeException("版本名称和版本号不能为空");
        }

        // 检查版本名称是否已存在
        if (versionMapper.checkVersionNameExists(dto.getVersionName(), null) > 0) {
            throw new RuntimeException("版本名称已存在");
        }

        // 检查版本号是否已存在
        if (versionMapper.checkVersionCodeExists(dto.getVersionCode(), null) > 0) {
            throw new RuntimeException("版本号已存在");
        }

        CsVoiceApkVersion version = new CsVoiceApkVersion();
        BeanUtils.copyProperties(dto, version);
        
        // 设置默认值
        if (version.getIsMajorUpdate() == null) {
            version.setIsMajorUpdate(0);
        }
        if (version.getForceUpdate() == null) {
            version.setForceUpdate(0);
        }
        
        version.setCreateTime(LocalDateTime.now());
        version.setUpdateTime(LocalDateTime.now());
        version.setIsDeleted(0);

        return versionMapper.insert(version) > 0;
    }

    @Override
    @Transactional
    public boolean updateVersion(VoiceApkVersionDto dto) {
        if (dto == null || dto.getId() == null) {
            throw new RuntimeException("版本ID不能为空");
        }

        if (dto.getVersionName() == null || dto.getVersionCode() == null) {
            throw new RuntimeException("版本名称和版本号不能为空");
        }

        // 检查版本是否存在
        CsVoiceApkVersion existingVersion = versionMapper.selectById(dto.getId());
        if (existingVersion == null) {
            throw new RuntimeException("版本不存在");
        }

        // 检查版本名称是否已被其他版本使用
        if (versionMapper.checkVersionNameExists(dto.getVersionName(), dto.getId()) > 0) {
            throw new RuntimeException("版本名称已存在");
        }

        // 检查版本号是否已被其他版本使用
        if (versionMapper.checkVersionCodeExists(dto.getVersionCode(), dto.getId()) > 0) {
            throw new RuntimeException("版本号已存在");
        }

        CsVoiceApkVersion version = new CsVoiceApkVersion();
        BeanUtils.copyProperties(dto, version);
        
        // 设置默认值
        if (version.getIsMajorUpdate() == null) {
            version.setIsMajorUpdate(0);
        }
        if (version.getForceUpdate() == null) {
            version.setForceUpdate(0);
        }
        
        version.setUpdateTime(LocalDateTime.now());

        return versionMapper.update(version) > 0;
    }

    @Override
    @Transactional
    public boolean deleteVersion(Long id) {
        if (id == null) {
            throw new RuntimeException("版本ID不能为空");
        }

        // 检查版本是否存在
        CsVoiceApkVersion version = versionMapper.selectById(id);
        if (version == null) {
            throw new RuntimeException("版本不存在");
        }

        return versionMapper.deleteById(id) > 0;
    }
}

