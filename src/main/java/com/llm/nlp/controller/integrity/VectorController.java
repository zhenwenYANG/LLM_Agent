package com.llm.nlp.controller.integrity;

import com.llm.nlp.dto.vector.SearchResultWithFileName;
import com.llm.nlp.repository.vector.VectorChunkRepository;
import com.llm.nlp.service.vector.VectorizationService;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/api/integrity/vector")
public class VectorController {

	@Resource
	private VectorizationService vectorizationService;

	@PostMapping("/vectorize/{fileId}")
	public String vectorize(@PathVariable("fileId") Long fileId,
	                       @RequestParam(value = "chunk", required = false) Integer chunk,
	                       @RequestParam(value = "overlap", required = false) Integer overlap) throws Exception {
		vectorizationService.vectorizeFile(fileId, chunk, overlap);
		return "OK";
	}


	@GetMapping("/search")
	public List<SearchResultWithFileName> search(@RequestParam(value = "kbId", required = false) Long kbId,
	                                            @RequestParam(value = "fileId", required = false) Long fileId,
	                                            @RequestParam("content") String content,
	                                            @RequestParam(value = "k", defaultValue = "10") Integer k) {
		if (fileId != null) {
			return vectorizationService.searchByFileIdWithFileName(fileId, content, k);
		}
		if (kbId == null) {
			throw new IllegalArgumentException("kbId or fileId must be provided");
		}
		return vectorizationService.searchWithFileName(kbId, content, k);
	}
}