package com.llm.nlp.service.vector;

import com.llm.nlp.dto.vector.SearchResultWithFileName;
import com.llm.nlp.entity.integrity.CsKnowledgeFile;
import com.llm.nlp.mapper.integrity.CsKnowledgeFileMapper;
import com.llm.nlp.repository.vector.VectorChunkRepository;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class VectorizationService {

    @Resource
    private CsKnowledgeFileMapper csKnowledgeFileMapper;

    @Resource
    private MarkdownChunker markdownChunker;

    @Resource
    private EmbeddingClient embeddingClient;

    @Resource
    private VectorChunkRepository vectorChunkRepository;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    /**
     * Vectorize a single file by its id (MySQL id), reading markdown from MinIO public URL.
     */
    @Transactional
    public void vectorizeFile(long knowledgeFileId, Integer overrideChunk, Integer overrideOverlap) throws Exception {
        CsKnowledgeFile file = csKnowledgeFileMapper.selectById(knowledgeFileId);
        if (file == null) {
            throw new IllegalArgumentException("File not found: " + knowledgeFileId);
        }
        if (file.getMarkdownPath() == null || file.getMarkdownPath().isBlank()) {
            throw new IllegalStateException("markdown_path is empty for file id=" + knowledgeFileId);
        }

        // Fetch markdown content via HTTP
        String markdown = fetchText(file.getMarkdownPath());

        // Read kb chunk/overlap from MySQL if available (optional; if you have direct selectById, use it). For now, use overrides or defaults
        int chunk = overrideChunk != null ? overrideChunk : 1000;
        int overlap = overrideOverlap != null ? overrideOverlap : 150;

        List<MarkdownChunker.Chunk> parts = markdownChunker.chunk(markdown, chunk, overlap);
        // 释放大字符串引用，便于 GC
        markdown = null;

        final int BATCH = 64;
        List<VectorChunkRepository.ChunkRow> rows = new ArrayList<>(BATCH);
        for (int i = 0; i < parts.size(); i++) {
            MarkdownChunker.Chunk c = parts.get(i);
            // 额外的安全检查：确保没有null bytes到达数据库
            String safeText = c.text.replace("\u0000", " ");
            float[] emb = embeddingClient.embed(safeText);
            // normalize to unit vector for cosine search
            double norm = 0.0d;
            for (float v : emb) norm += v * v;
            norm = Math.sqrt(Math.max(norm, 1e-12));
            for (int k = 0; k < emb.length; k++) emb[k] = (float) (emb[k] / norm);
            rows.add(new VectorChunkRepository.ChunkRow(
                    file.getKnowledgeBaseId(),
                    file.getId(),
                    c.index,
                    safeText,
                    safeText,
                    safeText.length(),
                    emb
            ));

            if (rows.size() >= BATCH) {
                vectorChunkRepository.upsertChunks(rows);
                rows.clear();
            }
        }
        if (!rows.isEmpty()) {
            vectorChunkRepository.upsertChunks(rows);
            rows.clear();
        }
        // 帮助 GC
        parts.clear();
    }

    public List<VectorChunkRepository.SearchResult> search(long knowledgeBaseId, String query, int topK) {
        float[] q = embeddingClient.embed(query);
        List<VectorChunkRepository.SearchResult> initial = vectorChunkRepository.searchTopK(knowledgeBaseId, q, topK);
        return rerank(query, initial);
    }

    public List<VectorChunkRepository.SearchResult> searchByFileId(long knowledgeFileId, String query, int topK) {
        float[] q = embeddingClient.embed(query);
        List<VectorChunkRepository.SearchResult> initial = vectorChunkRepository.searchTopKByFileId(knowledgeFileId, q, topK);
        return rerank(query, initial);
    }

    /**
     * 搜索向量并返回包含文件名的结果
     */
    public List<SearchResultWithFileName> searchWithFileName(long knowledgeBaseId, String query, int topK) {
        List<VectorChunkRepository.SearchResult> searchResults = search(knowledgeBaseId, query, topK);
        return convertToSearchResultWithFileName(searchResults);
    }

    /**
     * 根据文件ID搜索向量并返回包含文件名的结果
     */
    public List<SearchResultWithFileName> searchByFileIdWithFileName(long knowledgeFileId, String query, int topK) {
        List<VectorChunkRepository.SearchResult> searchResults = searchByFileId(knowledgeFileId, query, topK);
        return convertToSearchResultWithFileName(searchResults);
    }

    /**
     * 将搜索结果转换为包含文件名的结果
     */
    private List<SearchResultWithFileName> convertToSearchResultWithFileName(List<VectorChunkRepository.SearchResult> searchResults) {
        if (searchResults.isEmpty()) {
            return new ArrayList<>();
        }

        // 提取所有不重复的文件ID
        Set<Long> fileIds = searchResults.stream()
                .map(VectorChunkRepository.SearchResult::knowledgeFileId)
                .collect(Collectors.toSet());

        // 批量查询文件信息
        List<CsKnowledgeFile> files = csKnowledgeFileMapper.selectByIds(new ArrayList<>(fileIds));
        
        // 建立fileId到fileName的映射
        Map<Long, String> fileNameMap = files.stream()
                .collect(Collectors.toMap(CsKnowledgeFile::getId, CsKnowledgeFile::getFileName));

        // 转换搜索结果
        return searchResults.stream()
                .map(result -> new SearchResultWithFileName(
                        result.id(),
                        result.knowledgeFileId(),
                        fileNameMap.getOrDefault(result.knowledgeFileId(), "未知文件"),
                        result.chunkIndex(),
                        result.contentText(),
                        result.distance(),
                        result.rerankScore()
                ))
                .collect(Collectors.toList());
    }

    private List<VectorChunkRepository.SearchResult> rerank(String query, List<VectorChunkRepository.SearchResult> initial) {
        try {
            List<VectorChunkRepository.SearchResult> withScores = new ArrayList<>(initial.size());
            List<String> passages = new ArrayList<>(initial.size());
            for (VectorChunkRepository.SearchResult r : initial) {
                passages.add(r.contentText());
            }
            List<Double> scores = ReRankClient.rerank(query, passages);
            for (int i = 0; i < initial.size(); i++) {
                VectorChunkRepository.SearchResult r = initial.get(i);
                double s = (scores != null && i < scores.size() && scores.get(i) != null) ? scores.get(i) : -1.0;
                withScores.add(new VectorChunkRepository.SearchResult(r.id(), r.knowledgeFileId(), r.chunkIndex(), r.contentText(), r.distance(), s));
            }
            withScores.sort((a, b) -> Double.compare(b.rerankScore() != null ? b.rerankScore() : -1.0, a.rerankScore() != null ? a.rerankScore() : -1.0));
            return withScores;
        } catch (Exception e) {
            return initial;
        }
    }

    private String fetchText(String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url)).GET().build();
        HttpResponse<byte[]> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofByteArray());
        if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
            String raw = new String(resp.body(), StandardCharsets.UTF_8);
            String trimmed = raw.trim();
            // 若为 JSON（MinerU often returns {"content": "..."}），提取 content 字段
            if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
                try {
                    com.fasterxml.jackson.databind.JsonNode node = new com.fasterxml.jackson.databind.ObjectMapper().readTree(trimmed);
                    if (node.has("content") && node.get("content").isTextual()) {
                        return node.get("content").asText(); // JSON 解析自动去转义
                    }
                    // 兼容 {segments:[{content:"..."}, ...]}
                    if (node.has("segments") && node.get("segments").isArray()) {
                        StringBuilder sb = new StringBuilder();
                        for (com.fasterxml.jackson.databind.JsonNode seg : node.get("segments")) {
                            if (seg.has("content")) sb.append(seg.get("content").asText()).append("\n\n");
                        }
                        String s = sb.toString().trim();
                        if (!s.isEmpty()) return s;
                    }
                } catch (Exception ignore) { /* fall back to raw */ }
            }
            return raw;
        }
        throw new IllegalStateException("Failed to fetch markdown: status=" + resp.statusCode());
    }
}