package com.llm.nlp.service;

import com.llm.nlp.dto.ApiCategoryBindDto;
import com.llm.nlp.dto.ApiCategoryTreeDto;
import com.llm.nlp.dto.ApiCategoryTreeResponseDto;
import com.llm.nlp.entity.ApiCategory;

import java.util.List;

public interface ApiCategoryService {
    
    /**
     * 创建目录
     */
    Long createCategory(ApiCategory category);
    
    /**
     * 更新目录
     */
    boolean updateCategory(ApiCategory category);
    
    /**
     * 删除目录（会同时删除子目录和关联关系）
     */
    boolean deleteCategory(Long id);
    
    /**
     * 根据ID获取目录
     */
    ApiCategory getCategoryById(Long id);
    
    /**
     * 获取所有目录（平铺列表）
     */
    List<ApiCategory> getAllCategories();
    
    /**
     * 获取目录树结构（包含未绑定API列表）
     */
    ApiCategoryTreeResponseDto getCategoryTree();
    
    /**
     * 获取指定目录的子目录
     */
    List<ApiCategory> getChildCategories(Long parentId);
    
    /**
     * 绑定API到目录（如果已绑定其他目录会先解绑）
     */
    boolean bindApiToCategories(ApiCategoryBindDto bindDto);
    
    /**
     * 解绑API与目录的关系
     */
    boolean unbindApiFromCategory(Long apiId, Long categoryId);
    
    /**
     * 解绑API与所有目录的关系
     */
    boolean unbindApiFromAllCategories(Long apiId);
    
    /**
     * 获取API所属的目录列表
     */
    List<ApiCategory> getApiCategories(Long apiId);
    
    /**
     * 获取目录下的API列表（只包含ID和名称）
     */
    List<ApiCategoryTreeDto.ApiSimpleDto> getCategoryApis(Long categoryId);
} 