package com.llm.nlp.controller.integrity;

import com.llm.nlp.dto.vector.SearchResultWithFileName;
import com.llm.nlp.entity.integrity.CsKnowledgeFile;
import com.llm.nlp.mapper.integrity.CsKnowledgeFileMapper;
import com.llm.nlp.repository.vector.VectorChunkRepository;
import com.llm.nlp.service.vector.VectorizationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/integrity/vector")
public class VectorController {

	@Resource
	private VectorizationService vectorizationService;

	@Autowired
	private CsKnowledgeFileMapper knowledgeFileMapper;

	@PostMapping("/vectorize/{fileId}")
	public String vectorize(@PathVariable("fileId") Long fileId,
	                       @RequestParam(value = "chunk", required = false) Integer chunk,
	                       @RequestParam(value = "overlap", required = false) Integer overlap) throws Exception {
		vectorizationService.vectorizeFile(fileId, chunk, overlap);
		return "OK";
	}


	@GetMapping("/search")
	public List<Map<String, Object>> search(@RequestParam(value = "kbId", required = false) Long kbId,
	                                        @RequestParam(value = "fileId", required = false) Long fileId,
	                                        @RequestParam("content") String content,
	                                        @RequestParam(value = "k", defaultValue = "10") Integer k) {
		// 获取搜索结果
		List<SearchResultWithFileName> searchResults;
		if (fileId != null) {
			searchResults = vectorizationService.searchByFileIdWithFileName(fileId, content, k);
		} else if (kbId != null) {
			searchResults = vectorizationService.searchWithFileName(kbId, content, k);
		} else {
			throw new IllegalArgumentException("kbId or fileId must be provided");
		}

		// 收集所有不重复的 knowledgeFileId
		Set<Long> fileIds = searchResults.stream()
				.map(SearchResultWithFileName::knowledgeFileId)
				.filter(Objects::nonNull)
				.collect(Collectors.toSet());

		// 批量查询文件信息
		Map<Long, Map<String, Object>> fileInfoMap;
		if (!fileIds.isEmpty()) {
			List<CsKnowledgeFile> files = knowledgeFileMapper.selectByIds(new ArrayList<>(fileIds));
			
			// 构建 fileId -> 文件信息 的映射
			fileInfoMap = files.stream()
					.collect(Collectors.toMap(
							CsKnowledgeFile::getId,
							file -> {
								Map<String, Object> fileInfo = new HashMap<>();
								fileInfo.put("id", file.getId());
								fileInfo.put("knowledgeBaseId", file.getKnowledgeBaseId());
								fileInfo.put("fileName", file.getFileName());
								fileInfo.put("filePath", file.getFilePath());
								fileInfo.put("fileSize", file.getFileSize());
								fileInfo.put("createTime", file.getCreateTime());
								fileInfo.put("minerId", file.getMinerId());
								fileInfo.put("pdfLayoutPath", file.getPdfLayoutPath());
								fileInfo.put("contentBlockPath", file.getContentBlockPath());
								fileInfo.put("enhanceLayoutPath", file.getEnhanceLayoutPath());
								fileInfo.put("contentListPath", file.getContentListPath());
								fileInfo.put("markdownPath", file.getMarkdownPath());
								fileInfo.put("graphmlPath", file.getGraphmlPath());
								fileInfo.put("neo4jStatus", file.getNeo4jStatus());
								return fileInfo;
							}
					));
		} else {
            fileInfoMap = new HashMap<>();
        }

        // 将搜索结果转换为包含文件信息的 List
		List<Map<String, Object>> searchResultsWithFileInfo = searchResults.stream()
				.map(result -> {
					Map<String, Object> resultMap = new HashMap<>();
					resultMap.put("id", result.id());
					resultMap.put("knowledgeFileId", result.knowledgeFileId());
					resultMap.put("fileName", result.fileName());
					resultMap.put("chunkIndex", result.chunkIndex());
					resultMap.put("contentText", result.contentText());
					resultMap.put("distance", result.distance());
					resultMap.put("rerankScore", result.rerankScore());
					// 在每个搜索结果中添加完整的文件信息
					if (result.knowledgeFileId() != null && fileInfoMap.containsKey(result.knowledgeFileId())) {
						resultMap.put("knowledgeFileInfo", fileInfoMap.get(result.knowledgeFileId()));
					}
					return resultMap;
				})
				.collect(Collectors.toList());

		// 直接返回包含文件信息的搜索结果数组
		return searchResultsWithFileInfo;
	}
}