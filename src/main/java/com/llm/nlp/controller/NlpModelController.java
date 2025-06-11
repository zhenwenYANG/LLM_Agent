package com.llm.nlp.controller;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.entity.NlpModel;
import com.llm.nlp.service.NlpModelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/models")
public class NlpModelController {

    @Autowired
    private NlpModelService nlpModelService;

    @GetMapping
    public ApiResult<List<NlpModel>> getAllModels() {
        return ApiResult.success(nlpModelService.getAllModels());
    }

    @GetMapping("/{id}")
    public ApiResult<NlpModel> getModelById(@PathVariable Integer id) {
        return ApiResult.success(nlpModelService.getModelById(id));
    }

    @GetMapping("/group/{group}")
    public ApiResult<List<NlpModel>> getModelsByGroup(@PathVariable String group) {
        return ApiResult.success(nlpModelService.getModelsByGroup(group));
    }

    @GetMapping("/model/{modelId}")
    public ApiResult<NlpModel> getModelByModelId(@PathVariable String modelId) {
        return ApiResult.success(nlpModelService.getModelByModelId(modelId));
    }
} 