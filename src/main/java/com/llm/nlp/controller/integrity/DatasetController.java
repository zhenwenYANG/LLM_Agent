package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.entity.integrity.CsDataset;
import com.llm.nlp.dto.integrity.UpdateDatasetQaRequest;
import com.llm.nlp.service.integrity.DatasetService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/integrity/datasets")
public class DatasetController {

    @Resource
    private DatasetService datasetService;

    /**
     * 查询数据集（本地分页）。若本地无数据则先全量同步（999999）后，再分页返回本地数据。
     */
    @GetMapping
    public ApiResult<java.util.Map<String, Object>> list(@RequestParam("knowledgeBaseId") Long knowledgeBaseId,
                                                         @RequestParam("fileId") Long fileId,
                                                         @RequestParam(value = "page", defaultValue = "1") int page,
                                                         @RequestParam(value = "pageSize", defaultValue = "10") int pageSize) {
        try {
            if (knowledgeBaseId == null || fileId == null) {
                return ApiResult.error("knowledgeBaseId 和 fileId 不能为空");
            }
            java.util.Map<String, Object> result = datasetService.listDatasets(knowledgeBaseId, fileId, page, pageSize);
            return ApiResult.success(result);
        } catch (Exception e) {
            log.error("list datasets error: kbId={}, fileId={}, err={}", knowledgeBaseId, fileId, e.getMessage(), e);
            return ApiResult.error("查询失败: " + e.getMessage());
        }
    }

    /**
     * 手动刷新（直接从第三方拉取并更新本地）
     */
    @PostMapping("/refresh")
    public ApiResult<List<CsDataset>> refresh(@RequestParam("knowledgeBaseId") Long knowledgeBaseId,
                                              @RequestParam("fileId") Long fileId) {
        try {
            if (knowledgeBaseId == null || fileId == null) {
                return ApiResult.error("knowledgeBaseId 和 fileId 不能为空");
            }
            List<CsDataset> list = datasetService.refreshFromRemote(knowledgeBaseId, fileId);
            return ApiResult.success(list);
        } catch (Exception e) {
            log.error("refresh datasets error: kbId={}, fileId={}, err={}", knowledgeBaseId, fileId, e.getMessage(), e);
            return ApiResult.error("刷新失败: " + e.getMessage());
        }
    }

    /**
     * 更新指定记录的 question 与 answer，同时更新其哈希值。
     */
    @PutMapping("/{id}/qa")
    public ApiResult<Boolean> updateQa(@PathVariable("id") Long id,
                                       @RequestBody UpdateDatasetQaRequest req) {
        try {
            if (id == null) {
                return ApiResult.error("id 不能为空");
            }
            boolean ok = datasetService.updateQuestionAndAnswer(id, req.getQuestion(), req.getAnswer());
            return ok ? ApiResult.success(true) : ApiResult.error("更新失败");
        } catch (Exception e) {
            log.error("update dataset qa error: id={}, err={}", id, e.getMessage(), e);
            return ApiResult.error("更新失败: " + e.getMessage());
        }
    }
}


