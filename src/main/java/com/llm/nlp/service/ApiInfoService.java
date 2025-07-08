package com.llm.nlp.service;

import com.llm.nlp.dto.ApiInfoDetailDto;
import com.llm.nlp.dto.ApiInfoWithDescriptionsDto;
import com.llm.nlp.entity.ApiInfo;
import java.util.List;

public interface ApiInfoService {
    
    /**
     * 创建API信息
     */
    Long createApiInfo(ApiInfo apiInfo);
    
    /**
     * 同时创建API信息和字段描述，并返回完整信息
     */
    ApiInfoDetailDto createApiInfoWithDescriptions(ApiInfoWithDescriptionsDto dto);
    
    /**
     * 同时更新API信息和字段描述，并返回完整信息
     */
    ApiInfoDetailDto updateApiInfoWithDescriptions(Long id, ApiInfoWithDescriptionsDto dto);
    
    /**
     * 更新API信息
     */
    boolean updateApiInfo(ApiInfo apiInfo);
    
    /**
     * 删除API信息
     */
    boolean deleteApiInfo(Long id);
    
    /**
     * 根据ID获取API信息
     */
    ApiInfo getApiInfoById(Long id);
    
    /**
     * 根据ID获取API详细信息（包含字段描述）
     */
    ApiInfoDetailDto getApiInfoDetailById(Long id);
    
    /**
     * 获取所有API信息，支持可选的用户过滤
     */
    List<ApiInfo> getAllApiInfo(String user);
    
    /**
     * 分页查询API信息，支持可选的用户过滤
     */
    List<ApiInfo> getApiInfoByPage(int page, int size, String user);
    
    /**
     * 获取总数，支持可选的用户过滤
     */
    int getTotalCount(String user);
} 