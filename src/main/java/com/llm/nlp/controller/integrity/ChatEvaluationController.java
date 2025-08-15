package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.entity.integrity.CsEvaluationDimension;
import com.llm.nlp.entity.integrity.CsEvaluationQueue;
import com.llm.nlp.dto.integrity.EvaluationQueueDto;
import com.llm.nlp.service.integrity.CsEvaluationDimensionService;
import com.llm.nlp.service.integrity.CsEvaluationQueueService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/integrity/chat-evaluation")
public class ChatEvaluationController {

	@Resource
	private CsEvaluationDimensionService evaluationDimensionService;

	@Resource
	private CsEvaluationQueueService evaluationQueueService;

	@PostMapping("/dimension")
	public ApiResult<Boolean> add(@RequestBody CsEvaluationDimension record) {
		String err = evaluationDimensionService.add(record);
		return err == null ? ApiResult.success(true, "创建成功") : ApiResult.error(err);
	}

	@PutMapping("/dimension/{id}")
	public ApiResult<Boolean> update(@PathVariable Long id, @RequestBody CsEvaluationDimension record) {
		record.setId(id);
		String err = evaluationDimensionService.update(record);
		return err == null ? ApiResult.success(true, "更新成功") : ApiResult.error(err);
	}

	@DeleteMapping("/dimension/{id}")
	public ApiResult<Boolean> delete(@PathVariable Long id) {
		String err = evaluationDimensionService.delete(id);
		return err == null ? ApiResult.success(true, "删除成功") : ApiResult.error(err);
	}

	@GetMapping("/dimension/{id}")
	public ApiResult<CsEvaluationDimension> getById(@PathVariable Long id) {
		return ApiResult.success(evaluationDimensionService.getById(id));
	}

	@GetMapping("/dimension/list")
	public ApiResult<List<CsEvaluationDimension>> list(@RequestParam(required = false) String name) {
		return ApiResult.success(evaluationDimensionService.listAll(name));
	}

	// 评估队列 CRUD
	@PostMapping("/queue")
	public ApiResult<Boolean> addQueue(@RequestBody CsEvaluationQueue record) {
		String err = evaluationQueueService.add(record);
		return err == null ? ApiResult.success(true, "创建成功") : ApiResult.error(err);
	}

	@PutMapping("/queue/{id}")
	public ApiResult<Boolean> updateQueue(@PathVariable Long id, @RequestBody CsEvaluationQueue record) {
		record.setId(id);
		String err = evaluationQueueService.update(record);
		return err == null ? ApiResult.success(true, "更新成功") : ApiResult.error(err);
	}

	@DeleteMapping("/queue/{id}")
	public ApiResult<Boolean> deleteQueue(@PathVariable Long id) {
		String err = evaluationQueueService.delete(id);
		return err == null ? ApiResult.success(true, "删除成功") : ApiResult.error(err);
	}

	@GetMapping("/queue/{id}")
	public ApiResult<EvaluationQueueDto> getQueue(@PathVariable Long id) {
		return ApiResult.success(evaluationQueueService.getDetail(id));
	}

	@GetMapping("/queue/list")
	public ApiResult<List<EvaluationQueueDto>> listQueues(@RequestParam(required = false) String name) {
		return ApiResult.success(evaluationQueueService.listAll(name));
	}
}