package com.llm.nlp.mapper;

import com.llm.nlp.entity.ApiCategoryRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ApiCategoryRelationMapper {
    
    // 插入关系
    int insert(ApiCategoryRelation relation);
    
    // 批量插入关系
    int batchInsert(@Param("relations") List<ApiCategoryRelation> relations);
    
    // 删除关系
    int deleteById(@Param("id") Long id);
    
    // 根据API ID删除所有关系
    int deleteByApiId(@Param("apiId") Long apiId);
    
    // 根据目录ID删除所有关系
    int deleteByCategoryId(@Param("categoryId") Long categoryId);
    
    // 删除指定API和目录的关系
    int deleteByApiIdAndCategoryId(@Param("apiId") Long apiId, @Param("categoryId") Long categoryId);
    
    // 根据API ID查询所属目录
    List<ApiCategoryRelation> selectByApiId(@Param("apiId") Long apiId);
    
    // 根据目录ID查询包含的API
    List<ApiCategoryRelation> selectByCategoryId(@Param("categoryId") Long categoryId);
    
    // 查询API在指定目录中的关系
    ApiCategoryRelation selectByApiIdAndCategoryId(@Param("apiId") Long apiId, @Param("categoryId") Long categoryId);
    
    // 查询所有关系
    List<ApiCategoryRelation> selectAll();
} 