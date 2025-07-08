package com.llm.nlp.controller;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.ApiInfoDetailDto;
import com.llm.nlp.dto.ApiInfoWithDescriptionsDto;
import com.llm.nlp.entity.ApiInfo;
import com.llm.nlp.service.ApiInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/info")
public class ApiInfoController {
    
    @Autowired
    private ApiInfoService apiInfoService;
    
    /**
     * 创建API信息
     */
    @PostMapping
    public ApiResult<Long> createApiInfo(@RequestBody ApiInfo apiInfo) {
        try {
            Long id = apiInfoService.createApiInfo(apiInfo);
            if (id != null) {
                return ApiResult.success(id);
            } else {
                return ApiResult.error("创建失败");
            }
        } catch (Exception e) {
            return ApiResult.error("创建异常: " + e.getMessage());
        }
    }
    
    /**
     * 同时创建API信息和字段描述，并返回完整信息
     */
    @PostMapping("/addApiAndDescription")
    public ApiResult<ApiInfoDetailDto> createApiInfoWithDescriptions(@RequestBody ApiInfoWithDescriptionsDto dto) {
        try {
            ApiInfoDetailDto result = apiInfoService.createApiInfoWithDescriptions(dto);
            if (result != null) {
                return ApiResult.success(result, "创建成功");
            } else {
                return ApiResult.error("创建失败");
            }
        } catch (Exception e) {
            return ApiResult.error("创建异常: " + e.getMessage());
        }
    }
    
    /**
     * 同时更新API信息和字段描述，并返回完整信息
     */
    @PutMapping("/{id}/updateApiAndDescription")
    public ApiResult<ApiInfoDetailDto> updateApiInfoWithDescriptions(
            @PathVariable Long id, 
            @RequestBody ApiInfoWithDescriptionsDto dto) {
        try {
            ApiInfoDetailDto result = apiInfoService.updateApiInfoWithDescriptions(id, dto);
            if (result != null) {
                return ApiResult.success(result, "更新成功");
            } else {
                return ApiResult.error("更新失败");
            }
        } catch (Exception e) {
            return ApiResult.error("更新异常: " + e.getMessage());
        }
    }
    
    /**
     * 更新API信息
     */
    @PutMapping("/{id}")
    public ApiResult<Boolean> updateApiInfo(@PathVariable Long id, @RequestBody ApiInfo apiInfo) {
        try {
            apiInfo.setId(id);
            boolean result = apiInfoService.updateApiInfo(apiInfo);
            return result ? ApiResult.success(true) : ApiResult.error("更新失败");
        } catch (Exception e) {
            return ApiResult.error("更新异常: " + e.getMessage());
        }
    }
    
    /**
     * 删除API信息
     */
    @DeleteMapping("/{id}")
    public ApiResult<Boolean> deleteApiInfo(@PathVariable Long id) {
        try {
            boolean result = apiInfoService.deleteApiInfo(id);
            return result ? ApiResult.success(true) : ApiResult.error("删除失败");
        } catch (Exception e) {
            return ApiResult.error("删除异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据ID获取API信息
     */
    @GetMapping("/{id}")
    public ApiResult<ApiInfo> getApiInfo(@PathVariable Long id) {
        try {
            ApiInfo apiInfo = apiInfoService.getApiInfoById(id);
            return apiInfo != null ? ApiResult.success(apiInfo) : ApiResult.error("API信息不存在");
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 根据ID获取API详细信息（包含字段描述）
     */
    @GetMapping("/{id}/detail")
    public ApiResult<ApiInfoDetailDto> getApiInfoDetail(@PathVariable Long id) {
        try {
            ApiInfoDetailDto detailDto = apiInfoService.getApiInfoDetailById(id);
            return detailDto != null ? ApiResult.success(detailDto) : ApiResult.error("API信息不存在");
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 获取所有API信息
     */
    @GetMapping
    public ApiResult<List<ApiInfo>> getAllApiInfo(@RequestParam(required = false) String user) {
        try {
            List<ApiInfo> list = apiInfoService.getAllApiInfo(user);
            return ApiResult.success(list);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
    
    /**
     * 分页查询API信息
     */
    @GetMapping("/page")
    public ApiResult<Map<String, Object>> getApiInfoByPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String user) {
        try {
            List<ApiInfo> list = apiInfoService.getApiInfoByPage(page, size, user);
            int total = apiInfoService.getTotalCount(user);
            
            Map<String, Object> result = new HashMap<>();
            result.put("list", list);
            result.put("total", total);
            result.put("page", page);
            result.put("size", size);
            
            return ApiResult.success(result);
        } catch (Exception e) {
            return ApiResult.error("查询异常: " + e.getMessage());
        }
    }
} 