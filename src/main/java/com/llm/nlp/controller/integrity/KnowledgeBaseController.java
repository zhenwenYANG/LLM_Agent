package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.service.integrity.KnowledgeBaseService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/integrity/knowledge-base")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    /**
     * 查询知识库列表（可根据名称模糊搜索）
     */
    @GetMapping("/list")
    public ApiResult<List<KnowledgeBaseDto>> getKnowledgeBases(@RequestParam(value = "name", required = false) String name) {
        try {
            return ApiResult.success(knowledgeBaseService.getKnowledgeBases(name));
        } catch (Exception e) {
            return ApiResult.error("获取知识库列表失败：" + e.getMessage());
        }
    }

    /**
     * 新增知识库
     */
    @PostMapping
    public ApiResult<Boolean> addKnowledgeBase(@RequestBody KnowledgeBaseDto dto) {
        try {
            String err = knowledgeBaseService.addKnowledgeBase(dto);
            return err == null ? ApiResult.success(true, "创建成功") : ApiResult.error(err);
        } catch (Exception e) {
            return ApiResult.error("创建知识库失败：" + e.getMessage());
        }
    }

    /**
     * 更新知识库
     */
    @PutMapping
    public ApiResult<Boolean> updateKnowledgeBase(@RequestBody KnowledgeBaseDto dto) {
        try {
            String err = knowledgeBaseService.updateKnowledgeBase(dto);
            return err == null ? ApiResult.success(true, "更新成功") : ApiResult.error(err);
        } catch (Exception e) {
            return ApiResult.error("更新知识库失败：" + e.getMessage());
        }
    }

    /**
     * 删除知识库
     */
    @DeleteMapping("/{id}")
    public ApiResult<Boolean> deleteKnowledgeBase(@PathVariable Long id) {
        try {
            String err = knowledgeBaseService.deleteKnowledgeBase(id);
            return err == null ? ApiResult.success(true, "删除成功") : ApiResult.error(err);
        } catch (Exception e) {
            return ApiResult.error("删除知识库失败：" + e.getMessage());
        }
    }
} 