package com.llm.nlp.service;

import com.llm.nlp.dto.UpdateFieldDescriptionsDto;
import com.llm.nlp.entity.ApiFieldDescription;
import java.util.List;

public interface ApiFieldDescriptionService {
    
    /**
     * 创建字段描述
     */
    Long createFieldDescription(ApiFieldDescription fieldDescription);
    
    /**
     * 批量创建字段描述
     */
    boolean batchCreateFieldDescriptions(List<ApiFieldDescription> fieldDescriptions);
    
    /**
     * 更新字段描述
     */
    boolean updateFieldDescription(ApiFieldDescription fieldDescription);
    
    /**
     * 删除字段描述
     */
    boolean deleteFieldDescription(Long id);
    
    /**
     * 根据API ID删除所有字段描述
     */
    boolean deleteFieldDescriptionsByApiId(Long apiId);
    
    /**
     * 根据API ID更新所有字段描述（先删除再新增）
     */
    List<ApiFieldDescription> updateAllFieldDescriptionsByApiId(Long apiId, UpdateFieldDescriptionsDto dto);
    
    /**
     * 根据ID获取字段描述
     */
    ApiFieldDescription getFieldDescriptionById(Long id);
    
    /**
     * 根据API ID获取所有字段描述
     */
    List<ApiFieldDescription> getFieldDescriptionsByApiId(Long apiId);
    
    /**
     * 获取所有字段描述
     */
    List<ApiFieldDescription> getAllFieldDescriptions();
} 