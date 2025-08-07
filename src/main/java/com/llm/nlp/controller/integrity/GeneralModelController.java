package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.GeneralModelRequestDto;
import com.llm.nlp.service.integrity.GeneralModelService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 通用大模型接口，支持摘要和翻译。
 */
@RestController
@RequestMapping("/api/integrity/general")
public class GeneralModelController {

    @Resource
    private GeneralModelService generalModelService;

    @PostMapping
    public ApiResult<String> process(@RequestBody GeneralModelRequestDto requestDto) {
        String result = generalModelService.handleTask(requestDto.getType(), requestDto.getText(), requestDto.getTargetLang());
        return ApiResult.success(result);
    }
}
