package com.llm.nlp.service.vector;

import com.llm.nlp.entity.integrity.CsKnowledgeFile;
import com.llm.nlp.mapper.integrity.CsKnowledgeFileMapper;
import com.llm.nlp.repository.vector.VectorChunkRepository;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class VectorizationScheduler {

	@Resource
	private CsKnowledgeFileMapper csKnowledgeFileMapper;

	@Resource
	private VectorizationService vectorizationService;

	@Resource
	private VectorChunkRepository vectorChunkRepository;

	@Value("${vector.scheduler.enabled:true}")
	private boolean enabled;

	@Value("${vector.scheduler.batch-size:10}")
	private int batchSize;

	private static final Logger log = LoggerFactory.getLogger(VectorizationScheduler.class);

	/**
     * 每分钟检查一次：对尚未入库到 Postgres 的 markdown 文件执行向量化。
     */
	@Scheduled(fixedDelayString = "${vector.scheduler.fixed-delay-ms:60000}")
	public void run() {
		if (!enabled) return;
		List<CsKnowledgeFile> files = csKnowledgeFileMapper.selectAllWithMarkdown();
		log.info("vector scheduler: scanned {} markdown files", files == null ? 0 : files.size());
		if (files == null || files.isEmpty()) return;
		int processed = 0;
		Set<Long> seen = new HashSet<>();
		for (CsKnowledgeFile f : files) {
			if (processed >= batchSize) break;
			if (f.getId() == null || seen.contains(f.getId())) continue;
			boolean exists = hasAnyChunkForFile(f.getId());
			if (exists) {
				seen.add(f.getId());
				continue;
			}
			try {
				log.info("vector scheduler: vectorizing fileId={}, kbId={}", f.getId(), f.getKnowledgeBaseId());
				// 限制每轮单文件块数大小，通过较小 chunk 降低单次内存峰值
				vectorizationService.vectorizeFile(f.getId(), 1000, 150);
				processed++;
			} catch (Exception e) {
				log.error("vector scheduler: fileId={} failed: {}", f.getId(), e.getMessage());
			}
			seen.add(f.getId());
		}
		log.info("vector scheduler: processed {} files this round", processed);
	}

	private boolean hasAnyChunkForFile(Long fileId) {
		List<Integer> rows = vectorChunkRepository.searchTop1ByFileId(fileId);
		return !rows.isEmpty();
	}
}