package com.llm.nlp.service;

import com.llm.nlp.dto.UpdateFieldDescriptionsDto;
import com.llm.nlp.entity.ApiParamDescription;
import java.util.List;

public interface ApiParamDescriptionService {
    
    /**
     * 创建参数描述
     */
    Long createParamDescription(ApiParamDescription paramDescription);
    
    /**
     * 批量创建参数描述
     */
    boolean batchCreateParamDescriptions(List<ApiParamDescription> paramDescriptions);
    
    /**
     * 更新参数描述
     */
    boolean updateParamDescription(ApiParamDescription paramDescription);
    
    /**
     * 删除参数描述
     */
    boolean deleteParamDescription(Long id);
    
    /**
     * 根据API ID删除所有参数描述
     */
    boolean deleteParamDescriptionsByApiId(Long apiId);
    
    /**
     * 根据API ID更新所有参数描述（先删除再新增）
     */
    List<ApiParamDescription> updateAllParamDescriptionsByApiId(Long apiId, UpdateFieldDescriptionsDto dto);
    
    /**
     * 根据ID获取参数描述
     */
    ApiParamDescription getParamDescriptionById(Long id);
    
    /**
     * 根据API ID获取所有参数描述
     */
    List<ApiParamDescription> getParamDescriptionsByApiId(Long apiId);
    
    /**
     * 获取所有参数描述
     */
    List<ApiParamDescription> getAllParamDescriptions();
} 