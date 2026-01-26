package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.VoiceApkVersionDto;
import com.llm.nlp.entity.integrity.CsVoiceApkVersion;
import com.llm.nlp.service.integrity.CsVoiceApkVersionService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * APK版本管理控制器
 */
@RestController
@RequestMapping("/api/integrity/voice-apk-version")
public class VoiceApkVersionController {

    @Resource
    private CsVoiceApkVersionService versionService;

    /**
     * 获取所有版本列表
     * @param versionName 版本名称（可选，用于搜索）
     */
    @GetMapping("/list")
    public ApiResult<List<CsVoiceApkVersion>> getAllVersions(@RequestParam(required = false) String versionName) {
        try {
            List<CsVoiceApkVersion> versions = versionService.getAllVersions(versionName);
            return ApiResult.success(versions);
        } catch (Exception e) {
            return ApiResult.error("查询版本列表失败：" + e.getMessage());
        }
    }

    /**
     * 根据ID获取版本详情
     */
    @GetMapping("/{id}")
    public ApiResult<CsVoiceApkVersion> getVersionById(@PathVariable Long id) {
        try {
            CsVoiceApkVersion version = versionService.getVersionById(id);
            if (version == null) {
                return ApiResult.error("版本不存在");
            }
            return ApiResult.success(version);
        } catch (Exception e) {
            return ApiResult.error("查询版本详情失败：" + e.getMessage());
        }
    }

    /**
     * 获取最新版本
     */
    @GetMapping("/latest")
    public ApiResult<CsVoiceApkVersion> getLatestVersion() {
        try {
            CsVoiceApkVersion version = versionService.getLatestVersion();
            if (version == null) {
                return ApiResult.error("暂无版本信息");
            }
            return ApiResult.success(version);
        } catch (Exception e) {
            return ApiResult.error("查询最新版本失败：" + e.getMessage());
        }
    }

    /**
     * 新增版本
     */
    @PostMapping
    public ApiResult<Boolean> addVersion(@RequestBody VoiceApkVersionDto dto) {
        try {
            boolean result = versionService.addVersion(dto);
            return result ? ApiResult.success(true, "版本创建成功") : ApiResult.error("版本创建失败");
        } catch (Exception e) {
            return ApiResult.error("创建版本失败：" + e.getMessage());
        }
    }

    /**
     * 更新版本
     */
    @PutMapping("/{id}")
    public ApiResult<Boolean> updateVersion(@PathVariable Long id, @RequestBody VoiceApkVersionDto dto) {
        try {
            dto.setId(id);
            boolean result = versionService.updateVersion(dto);
            return result ? ApiResult.success(true, "版本更新成功") : ApiResult.error("版本更新失败");
        } catch (Exception e) {
            return ApiResult.error("更新版本失败：" + e.getMessage());
        }
    }

    /**
     * 删除版本（逻辑删除）
     */
    @DeleteMapping("/{id}")
    public ApiResult<Boolean> deleteVersion(@PathVariable Long id) {
        try {
            boolean result = versionService.deleteVersion(id);
            return result ? ApiResult.success(true, "版本删除成功") : ApiResult.error("版本删除失败");
        } catch (Exception e) {
            return ApiResult.error("删除版本失败：" + e.getMessage());
        }
    }
}

