package com.llm.nlp.controller;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.ApiInfoWithDescriptionsDto.DependencyDto;
import com.llm.nlp.entity.ApiDependency;
import com.llm.nlp.service.ApiDependencyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Controller for managing API dependency relationships.
 */
@RestController
@RequestMapping("/api/dependency")
public class ApiDependencyController {

    @Autowired
    private ApiDependencyService dependencyService;

    /**
     * Add dependency list for an API.
     */
    @PostMapping("/{apiId}")
    public ApiResult<Boolean> addDependencies(@PathVariable Long apiId, @RequestBody List<DependencyDto> body) {
        List<ApiDependency> list = new ArrayList<>();
        for (DependencyDto dto : body) {
            ApiDependency dep = new ApiDependency();
            dep.setDependsOn(dto.getDependsOn());
            dep.setRequired(dto.getRequired());
            list.add(dep);
        }
        boolean ok = dependencyService.addDependencies(apiId, list);
        return ok ? ApiResult.success(true) : ApiResult.error("添加依赖失败");
    }

    /**
     * Update dependency list for an API (delete then insert).
     */
    @PutMapping("/{apiId}")
    public ApiResult<Boolean> updateDependencies(@PathVariable Long apiId, @RequestBody List<DependencyDto> body) {
        List<ApiDependency> list = new ArrayList<>();
        for (DependencyDto dto : body) {
            ApiDependency dep = new ApiDependency();
            dep.setDependsOn(dto.getDependsOn());
            dep.setRequired(dto.getRequired());
            list.add(dep);
        }
        boolean ok = dependencyService.updateDependencies(apiId, list);
        return ok ? ApiResult.success(true) : ApiResult.error("更新依赖失败");
    }
}
