package com.llm.nlp.controller;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.ApiCategoryBindDto;
import com.llm.nlp.dto.ApiCategoryTreeDto;
import com.llm.nlp.dto.ApiCategoryTreeResponseDto;
import com.llm.nlp.entity.ApiCategory;
import com.llm.nlp.service.ApiCategoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/category")
public class ApiCategoryController {
    
    @Autowired
    private ApiCategoryService categoryService;
    
    /**
     * 创建目录
     */
    @PostMapping
    public ApiResult<Long> createCategory(@RequestBody ApiCategory category) {
        try {
            Long id = categoryService.createCategory(category);
            if (id != null) {
                return ApiResult.success(id, "目录创建成功");
            } else {
                return ApiResult.error("目录创建失败");
            }
        } catch (Exception e) {
            return ApiResult.error("创建异常: " + e.getMessage());
        }
    }
    
    /**
     * 更新目录
     */
    @PutMapping("/{id}")
    public ApiResult<Boolean> updateCategory(@PathVariable Long id, @RequestBody ApiCategory category) {
        try {
            category.setId(id);
            boolean result = categoryService.updateCategory(category);
            return result ? ApiResult.success(true, "目录更新成功") : ApiResult.error("目录更新失败");
        } catch (Exception e) {
            return ApiResult.error("更新异常: " + e.getMessage());
        }
    }
    
    /**
     * 删除目录
     */
    @DeleteMapping("/{id}")
    public ApiResult<Boolean> deleteCategory(@PathVariable Long id) {
        try {
            boolean result = categoryService.deleteCategory(id);
            return result ? ApiResult.success(true, "目录删除成功") : ApiResult.error("目录删除失败");
        } catch (Exception e) {
            return ApiResult.error("删除异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据ID获取目录
     */
    @GetMapping("/{id}")
    public ApiResult<ApiCategory> getCategory(@PathVariable Long id) {
        try {
            ApiCategory category = categoryService.getCategoryById(id);
            return category != null ? ApiResult.success(category) : ApiResult.error("目录不存在");
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 获取所有目录（平铺列表）
     */
    @GetMapping("/list")
    public ApiResult<List<ApiCategory>> getAllCategories(@RequestParam(required = false) String user) {
        try {
            List<ApiCategory> categories = categoryService.getAllCategories(user);
            return ApiResult.success(categories);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 获取目录树结构（包含未绑定API列表）
     */
    @GetMapping("/tree")
    public ApiResult<ApiCategoryTreeResponseDto> getCategoryTree(@RequestParam(required = false) String user) {
        try {
            ApiCategoryTreeResponseDto tree = categoryService.getCategoryTree(user);
            return ApiResult.success(tree);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 获取指定目录的子目录
     */
    @GetMapping("/{parentId}/children")
    public ApiResult<List<ApiCategory>> getChildCategories(@PathVariable Long parentId, @RequestParam(required = false) String user) {
        try {
            List<ApiCategory> children = categoryService.getChildCategories(parentId, user);
            return ApiResult.success(children);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 绑定API到目录（如果已绑定其他目录会先解绑）
     */
    @PostMapping("/bind")
    public ApiResult<Boolean> bindApiToCategories(@RequestBody ApiCategoryBindDto bindDto) {
        try {
            boolean result = categoryService.bindApiToCategories(bindDto);
            return result ? ApiResult.success(true, "绑定成功") : ApiResult.error("绑定失败");
        } catch (Exception e) {
            return ApiResult.error("绑定异常: " + e.getMessage());
        }
    }
    
    /**
     * 解绑API与指定目录的关系
     */
    @DeleteMapping("/unbind/{apiId}/{categoryId}")
    public ApiResult<Boolean> unbindApiFromCategory(@PathVariable Long apiId, @PathVariable Long categoryId) {
        try {
            boolean result = categoryService.unbindApiFromCategory(apiId, categoryId);
            return result ? ApiResult.success(true, "解绑成功") : ApiResult.error("解绑失败");
        } catch (Exception e) {
            return ApiResult.error("解绑异常: " + e.getMessage());
        }
    }
    
    /**
     * 解绑API与所有目录的关系
     */
    @DeleteMapping("/unbind/{apiId}")
    public ApiResult<Boolean> unbindApiFromAllCategories(@PathVariable Long apiId) {
        try {
            boolean result = categoryService.unbindApiFromAllCategories(apiId);
            return result ? ApiResult.success(true, "解绑成功") : ApiResult.error("解绑失败");
        } catch (Exception e) {
            return ApiResult.error("解绑异常: " + e.getMessage());
        }
    }
    
    /**
     * 获取API所属的目录列表
     */
    @GetMapping("/api/{apiId}/categories")
    public ApiResult<List<ApiCategory>> getApiCategories(@PathVariable Long apiId) {
        try {
            List<ApiCategory> categories = categoryService.getApiCategories(apiId);
            return ApiResult.success(categories);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 获取目录下的API列表（只包含ID和名称）
     */
    @GetMapping("/{categoryId}/apis")
    public ApiResult<List<ApiCategoryTreeDto.ApiSimpleDto>> getCategoryApis(@PathVariable Long categoryId, @RequestParam(required = false) String user) {
        try {
            List<ApiCategoryTreeDto.ApiSimpleDto> apis = categoryService.getCategoryApis(categoryId, user);
            return ApiResult.success(apis);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
} 