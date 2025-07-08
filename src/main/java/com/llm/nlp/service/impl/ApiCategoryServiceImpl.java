package com.llm.nlp.service.impl;

import com.llm.nlp.dto.ApiCategoryBindDto;
import com.llm.nlp.dto.ApiCategoryTreeDto;
import com.llm.nlp.dto.ApiCategoryTreeResponseDto;
import com.llm.nlp.entity.ApiCategory;
import com.llm.nlp.entity.ApiCategoryRelation;
import com.llm.nlp.entity.ApiInfo;
import com.llm.nlp.mapper.ApiCategoryMapper;
import com.llm.nlp.mapper.ApiCategoryRelationMapper;
import com.llm.nlp.mapper.ApiInfoMapper;
import com.llm.nlp.service.ApiCategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ApiCategoryServiceImpl implements ApiCategoryService {
    
    @Autowired
    private ApiCategoryMapper categoryMapper;
    
    @Autowired
    private ApiCategoryRelationMapper relationMapper;
    
    @Autowired
    private ApiInfoMapper apiInfoMapper;
    
    @Override
    public Long createCategory(ApiCategory category) {
        int result = categoryMapper.insert(category);
        return result > 0 ? category.getId() : null;
    }
    
    @Override
    public boolean updateCategory(ApiCategory category) {
        return categoryMapper.updateById(category) > 0;
    }
    
    @Override
    @Transactional
    public boolean deleteCategory(Long id) {
        // 1. 先递归删除所有子目录
        deleteChildCategories(id);
        
        // 2. 删除与API的关联关系
        relationMapper.deleteByCategoryId(id);
        
        // 3. 删除目录本身
        return categoryMapper.deleteById(id) > 0;
    }
    
    private void deleteChildCategories(Long parentId) {
        List<ApiCategory> children = categoryMapper.selectByParentId(parentId, null);
        for (ApiCategory child : children) {
            deleteChildCategories(child.getId());
            relationMapper.deleteByCategoryId(child.getId());
            categoryMapper.deleteById(child.getId());
        }
    }
    
    @Override
    public ApiCategory getCategoryById(Long id) {
        return categoryMapper.selectById(id);
    }
    
    @Override
    public List<ApiCategory> getAllCategories(String user) {
        return categoryMapper.selectAll(user);
    }
    
    @Override
    public ApiCategoryTreeResponseDto getCategoryTree(String user) {
        // 1. 获取所有目录（根据user参数过滤）
        List<ApiCategory> allCategories = categoryMapper.selectAll(user);
        
        // 2. 构建目录树
        List<ApiCategoryTreeDto> categoryTree = buildCategoryTree(allCategories, null, user);
        
        // 3. 获取未绑定的API列表（根据user参数过滤）
        List<ApiCategoryTreeResponseDto.UnboundApiDto> unboundApis = getUnboundApisForResponse(user);
        
        // 4. 构建响应对象
        ApiCategoryTreeResponseDto response = new ApiCategoryTreeResponseDto();
        response.setCategoryTree(categoryTree);
        response.setUnboundApis(unboundApis);
        
        return response;
    }
    
    private List<ApiCategoryTreeDto> buildCategoryTree(List<ApiCategory> allCategories, Long parentId, String user) {
        List<ApiCategoryTreeDto> treeNodes = new ArrayList<>();
        
        // 筛选出指定父级的目录
        List<ApiCategory> currentLevelCategories = allCategories.stream()
                .filter(category -> {
                    if (parentId == null) {
                        return category.getParentId() == null;
                    } else {
                        return parentId.equals(category.getParentId());
                    }
                })
                .collect(Collectors.toList());
        
        // 为每个目录构建树节点
        for (ApiCategory category : currentLevelCategories) {
            ApiCategoryTreeDto treeNode = new ApiCategoryTreeDto();
            treeNode.setId(category.getId());
            treeNode.setCategoryName(category.getCategoryName());
            treeNode.setParentId(category.getParentId());
            treeNode.setSortOrder(category.getSortOrder());
            treeNode.setDescription(category.getDescription());
            treeNode.setUser(category.getUser()); // 添加用户字段
            treeNode.setCreateTime(category.getCreateTime());
            treeNode.setUpdateTime(category.getUpdateTime());
            
            // 递归构建子目录
            treeNode.setChildren(buildCategoryTree(allCategories, category.getId(), user));
            
            // 获取目录下的API列表（传入查询参数中的user）
            treeNode.setApis(getCategoryApis(category.getId(), user));
            
            treeNodes.add(treeNode);
        }
        
        return treeNodes;
    }
    
    @Override
    public List<ApiCategory> getChildCategories(Long parentId, String user) {
        return categoryMapper.selectByParentId(parentId, user);
    }
    
    @Override
    @Transactional
    public boolean bindApiToCategories(ApiCategoryBindDto bindDto) {
        Long apiId = bindDto.getApiId();
        Long categoryId = bindDto.getCategoryId();
        
        if (apiId == null || categoryId == null) {
            return false;
        }
        
        // 1. 检查API是否已经绑定到其他目录
        List<ApiCategoryRelation> existingRelations = relationMapper.selectByApiId(apiId);
        
        // 2. 如果已绑定过其他目录，先解绑
        if (!existingRelations.isEmpty()) {
            relationMapper.deleteByApiId(apiId);
        }
        
        // 3. 绑定到新目录
        ApiCategoryRelation relation = new ApiCategoryRelation();
        relation.setApiId(apiId);
        relation.setCategoryId(categoryId);
        
        return relationMapper.insert(relation) > 0;
    }
    
    @Override
    public boolean unbindApiFromCategory(Long apiId, Long categoryId) {
        return relationMapper.deleteByApiIdAndCategoryId(apiId, categoryId) > 0;
    }
    
    @Override
    public boolean unbindApiFromAllCategories(Long apiId) {
        return relationMapper.deleteByApiId(apiId) >= 0; // 可能为0，表示没有绑定关系
    }
    
    @Override
    public List<ApiCategory> getApiCategories(Long apiId) {
        List<ApiCategoryRelation> relations = relationMapper.selectByApiId(apiId);
        List<ApiCategory> categories = new ArrayList<>();
        
        for (ApiCategoryRelation relation : relations) {
            ApiCategory category = categoryMapper.selectById(relation.getCategoryId());
            if (category != null) {
                categories.add(category);
            }
        }
        
        return categories;
    }
    
    @Override
    public List<ApiCategoryTreeDto.ApiSimpleDto> getCategoryApis(Long categoryId, String user) {
        List<ApiCategoryRelation> relations = relationMapper.selectByCategoryId(categoryId);
        List<ApiCategoryTreeDto.ApiSimpleDto> apiList = new ArrayList<>();
        
        for (ApiCategoryRelation relation : relations) {
            ApiInfo apiInfo = apiInfoMapper.selectById(relation.getApiId());
            if (apiInfo != null) {
                // 如果指定了用户，只返回该用户的API
                if (user == null || user.trim().isEmpty() || user.equals(apiInfo.getUser())) {
                    ApiCategoryTreeDto.ApiSimpleDto apiDto = new ApiCategoryTreeDto.ApiSimpleDto();
                    apiDto.setId(apiInfo.getId());
                    apiDto.setApiName(apiInfo.getApiName());
                    apiDto.setRequestMethod(apiInfo.getRequestMethod());
                    apiList.add(apiDto);
                }
            }
        }
        
        return apiList;
    }
    
    /**
     * 获取未绑定到任何目录的API列表（用于响应），支持用户过滤
     */
    private List<ApiCategoryTreeResponseDto.UnboundApiDto> getUnboundApisForResponse(String user) {
        // 1. 获取所有API（根据user参数过滤）
        List<ApiInfo> allApis = apiInfoMapper.selectAll(user);
        
        // 2. 获取所有已绑定的API ID
        List<ApiCategoryRelation> allRelations = relationMapper.selectAll();
        List<Long> boundApiIds = allRelations.stream()
                .map(ApiCategoryRelation::getApiId)
                .distinct()
                .collect(Collectors.toList());
        
        // 3. 筛选出未绑定的API
        List<ApiCategoryTreeResponseDto.UnboundApiDto> unboundApis = new ArrayList<>();
        for (ApiInfo apiInfo : allApis) {
            if (!boundApiIds.contains(apiInfo.getId())) {
                ApiCategoryTreeResponseDto.UnboundApiDto apiDto = new ApiCategoryTreeResponseDto.UnboundApiDto();
                apiDto.setId(apiInfo.getId());
                apiDto.setApiName(apiInfo.getApiName());
                apiDto.setRequestMethod(apiInfo.getRequestMethod());
                unboundApis.add(apiDto);
            }
        }
        
        return unboundApis;
    }
} 