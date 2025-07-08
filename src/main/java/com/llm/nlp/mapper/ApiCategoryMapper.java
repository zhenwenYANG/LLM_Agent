package com.llm.nlp.mapper;

import com.llm.nlp.entity.ApiCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ApiCategoryMapper {
    
    // 插入目录
    int insert(ApiCategory apiCategory);
    
    // 更新目录
    int updateById(ApiCategory apiCategory);
    
    // 删除目录
    int deleteById(@Param("id") Long id);
    
    // 根据ID查询目录
    ApiCategory selectById(@Param("id") Long id);
    
    // 查询所有目录，支持可选的用户过滤
    List<ApiCategory> selectAll(@Param("user") String user);
    
    // 根据父ID查询子目录，支持可选的用户过滤
    List<ApiCategory> selectByParentId(@Param("parentId") Long parentId, @Param("user") String user);
    
    // 查询根目录（parentId为null），支持可选的用户过滤
    List<ApiCategory> selectRootCategories(@Param("user") String user);
    
    // 检查目录是否有子目录
    int countByParentId(@Param("parentId") Long parentId);
} 