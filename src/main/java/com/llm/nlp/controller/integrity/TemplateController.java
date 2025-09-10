package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.TemplateDto;
import com.llm.nlp.entity.integrity.CsTemplate;
import com.llm.nlp.service.integrity.CsTemplateService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/integrity/template")
public class TemplateController {

    @Resource
    private CsTemplateService csTemplateService;

    @PostMapping
    public ApiResult<Boolean> add(@RequestBody TemplateDto dto) {
        boolean ok = csTemplateService.add(dto);
        return ok ? ApiResult.success(true, "创建成功") : ApiResult.error("创建失败");
    }

    @PutMapping
    public ApiResult<Boolean> update(@RequestBody TemplateDto dto) {
        boolean ok = csTemplateService.update(dto);
        return ok ? ApiResult.success(true, "更新成功") : ApiResult.error("更新失败");
    }

    @DeleteMapping("/{id}")
    public ApiResult<Boolean> delete(@PathVariable Long id) {
        boolean ok = csTemplateService.delete(id);
        return ok ? ApiResult.success(true, "删除成功") : ApiResult.error("删除失败");
    }

    @GetMapping("/{id}")
    public ApiResult<com.llm.nlp.dto.integrity.TemplateDto> getById(@PathVariable Long id) {
        return ApiResult.success(csTemplateService.getById(id));
    }

    @GetMapping("/list")
    public ApiResult<List<com.llm.nlp.dto.integrity.TemplateDto>> list(@RequestParam(required = false) String templateType,
                                            @RequestParam(required = false) String templateName,
                                            @RequestParam(required = false) Integer isEnabled,
                                            @RequestParam(required = false) Integer createdBy) {
        return ApiResult.success(csTemplateService.list(templateType, templateName, isEnabled, createdBy));
    }
}


