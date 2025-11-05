package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.KnowledgeFileDto;
import com.llm.nlp.entity.integrity.CsKnowledgeFile;
import com.llm.nlp.mapper.integrity.CsKnowledgeFileMapper;
import com.llm.nlp.repository.vector.VectorChunkRepository;
import com.llm.nlp.service.integrity.GraphMLImportService;
import com.llm.nlp.service.integrity.KnowledgeFileService;
import com.llm.nlp.service.integrity.MinioService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class KnowledgeFileServiceImpl implements KnowledgeFileService {

    @Resource
    private MinioService minioService;
    @Resource
    private CsKnowledgeFileMapper knowledgeFileMapper;
    @Resource
    private com.llm.nlp.config.MinerUProperties minerUProperties;
    @Resource
    private VectorChunkRepository vectorChunkRepository;
    @Resource
    private GraphMLImportService graphMLImportService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public java.util.Map<String, Object> uploadKnowledgeFileAsync(Long knowledgeBaseId, MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
        if (knowledgeBaseId == null) {
            throw new IllegalArgumentException("knowledgeBaseId 不能为空");
        }

        // 使用数据库统计最近24小时内未填充的记录作为并发占用度，不依赖内存缓存
        java.time.LocalDateTime threshold = java.time.LocalDateTime.now().minusHours(24);
        int inFlight = knowledgeFileMapper.countInFlightWithin1h(threshold);
        if (inFlight >= 2) {
            throw new RuntimeException("当前有较多上传任务在处理，请稍后重试");
        }
        String jobId;
        try {
            // 1. 源文件先入 MinIO
            String objectUrl = minioService.uploadKnowledgeFile(file);

            // 2. 调用异步上传接口，立即返回 job_id
            org.springframework.util.LinkedMultiValueMap<String, Object> body = new org.springframework.util.LinkedMultiValueMap<>();
            org.springframework.core.io.InputStreamResource resource = new org.springframework.core.io.InputStreamResource(file.getInputStream()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }

                @Override
                public long contentLength() {
                    return file.getSize();
                }
            };
            body.add("file", resource);
            org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
            headers.setContentType(org.springframework.http.MediaType.MULTIPART_FORM_DATA);
            org.springframework.http.HttpEntity<org.springframework.util.MultiValueMap<String, Object>> requestEntity = new org.springframework.http.HttpEntity<>(body, headers);

            String api = minerUProperties.getBaseUrl() + minerUProperties.getUploadAsyncPath();
            org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
            java.util.Map resp = restTemplate.postForObject(api, requestEntity, java.util.Map.class);
            if (resp == null || Boolean.FALSE.equals(resp.get("success"))) {
                throw new RuntimeException("第三方异步上传失败");
            }
            jobId = String.valueOf(resp.get("job_id"));

            // 3. 先插入记录（miner_id = jobId），后续轮询完成后更新各路径
            CsKnowledgeFile record = new CsKnowledgeFile();
            record.setKnowledgeBaseId(knowledgeBaseId);
            record.setFileName(file.getOriginalFilename());
            record.setFilePath(objectUrl);
            record.setCreateTime(LocalDateTime.now());
            double sizeKb = file.getSize() / 1024.0;
            java.math.BigDecimal bd = new java.math.BigDecimal(sizeKb).setScale(2, java.math.RoundingMode.HALF_UP);
            record.setFileSize(bd.doubleValue());
            record.setMinerId(jobId);
            record.setNeo4jStatus(0);
            knowledgeFileMapper.insert(record);

            java.util.Map<String, Object> data = new java.util.HashMap<>();
            data.put("job_id", jobId);
            data.put("message", resp.get("message"));
            data.put("success", resp.get("success"));
            data.put("record_id", record.getId());
            return data;
        } catch (Exception e) {
            throw e;
        }
    }

    @Override
    public com.llm.nlp.dto.integrity.KnowledgeFileDto queryStatusFromDb(String jobId) {
        if (jobId == null || jobId.isBlank()) {
            return null;
        }
        CsKnowledgeFile existing = knowledgeFileMapper.selectByMinerId(jobId);
        if (existing == null) return null;
        boolean filled = (existing.getMarkdownPath() != null && !existing.getMarkdownPath().isBlank()) ||
                (existing.getContentListPath() != null && !existing.getContentListPath().isBlank()) ||
                (existing.getPdfLayoutPath() != null && !existing.getPdfLayoutPath().isBlank()) ||
                (existing.getContentBlockPath() != null && !existing.getContentBlockPath().isBlank()) ||
                (existing.getEnhanceLayoutPath() != null && !existing.getEnhanceLayoutPath().isBlank());
        if (!filled) return null;
        com.llm.nlp.dto.integrity.KnowledgeFileDto dto = new com.llm.nlp.dto.integrity.KnowledgeFileDto();
        org.springframework.beans.BeanUtils.copyProperties(existing, dto);
        return dto;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finalizeJobFromThirdParty(String jobId) throws Exception {
        if (jobId == null || jobId.isBlank()) return;

        String api = minerUProperties.getBaseUrl() + minerUProperties.getGetAsyncResultPrefix() + jobId;
        org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        String respStr = restTemplate.getForObject(api, String.class);
        if (respStr == null) return;
        com.fasterxml.jackson.databind.JsonNode root = mapper.readTree(respStr);
        String status = root.has("status") ? root.get("status").asText() : "";
        if (!"finished".equalsIgnoreCase(status)) return;

        String outputId = root.has("output_id") ? root.get("output_id").asText() : jobId;
        CsKnowledgeFile existing = knowledgeFileMapper.selectByMinerId(jobId);
        if (existing == null) {
            // 兼容老逻辑：若以 output_id 作为 miner_id
            existing = knowledgeFileMapper.selectByMinerId(outputId);
        }
        if (existing == null) return;

        // 将数据库中的 miner_id 统一更新为 output_id，便于后续以 output_id 作为唯一标识
        if (outputId != null && !outputId.isBlank() && !outputId.equals(existing.getMinerId())) {
            knowledgeFileMapper.updateMinerIdById(existing.getId(), outputId);
            existing.setMinerId(outputId);
        }

        // 拉取5个接口并上传至 MinIO
        String prefixUrl = minerUProperties.getBaseUrl() + "/";
        java.util.Map<String, String> apiMap = new java.util.LinkedHashMap<>();
        apiMap.put("pdf_layout_path", "get_layout_pdf/" + outputId);
        apiMap.put("content_block_path", "get_middle_json/" + outputId);
        apiMap.put("enhance_layout_path", "get_enhanced_layout/" + outputId);
        apiMap.put("content_list_path", "get_content_list/" + outputId);
        apiMap.put("markdown_path", "view_markdown/" + outputId);

        java.util.Map<String, String> pathMap = new java.util.HashMap<>();
        for (java.util.Map.Entry<String, String> entry : apiMap.entrySet()) {
            String key = entry.getKey();
            String apiPath = prefixUrl + entry.getValue();

            String content = restTemplate.getForObject(apiPath, String.class);
            if (content == null) {
                throw new RuntimeException("调用接口" + apiPath + " 失败");
            }
            byte[] data;
            String contentType;
            String ext;
            if ("markdown_path".equals(key)) {
                com.fasterxml.jackson.databind.JsonNode node = mapper.readTree(content);
                String md;
                if (node != null && node.has("markdown")) {
                    md = node.get("markdown").asText();
                } else if (node != null && node.has("md_data")) {
                    md = node.get("md_data").asText();
                } else {
                    md = content;
                }
                // 重写 markdown 内相对图片地址为外网完整地址
                md = rewriteMarkdownImageUrls(md);
                data = md.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                contentType = "text/markdown";
                ext = ".md";
            } else {
                data = content.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                contentType = "application/json";
                ext = ".json";
            }

            String objectName = String.format("knowledge_file/miner_file/%s/%s%s", outputId, key, ext);
            String url = minioService.uploadBytes(data, objectName, contentType);
            pathMap.put(key, url);
        }

        knowledgeFileMapper.updateMinerPathsById(
                existing.getId(),
                pathMap.get("pdf_layout_path"),
                pathMap.get("content_block_path"),
                pathMap.get("enhance_layout_path"),
                pathMap.get("content_list_path"),
                pathMap.get("markdown_path")
        );
    }

    @Override
    public boolean deleteKnowledgeFile(Long id) throws Exception {
        CsKnowledgeFile file = knowledgeFileMapper.selectById(id);
        if (file == null) {
            return false;
        }

        log.info("开始删除知识库文件 ID={}, fileName={}, minerId={}", id, file.getFileName(), file.getMinerId());

        // 1. 删除向量数据（按 knowledge_file_id）
        try {
            int deletedVectors = vectorChunkRepository.deleteByKnowledgeFileId(id);
            log.info("删除文件 ID={} 的向量数据，共 {} 条", id, deletedVectors);
        } catch (Exception e) {
            log.error("删除文件 ID={} 的向量数据失败: {}", id, e.getMessage(), e);
            // 继续执行，不中断删除流程
        }

        // 2. 删除 Neo4j 中的图谱数据（按 minerId）
        if (file.getMinerId() != null && !file.getMinerId().isBlank()) {
            try {
                var result = graphMLImportService.deleteGraph(file.getMinerId());
                log.info("删除文件 ID={}, minerId={} 的 Neo4j 图谱数据: {}", id, file.getMinerId(), result);
            } catch (Exception e) {
                log.error("删除文件 ID={}, minerId={} 的 Neo4j 图谱数据失败: {}", id, file.getMinerId(), e.getMessage(), e);
                // 继续执行，不中断删除流程
            }
        }

        // 3. 调用 MinerU 删除远端文件
        if (file.getMinerId() != null && !file.getMinerId().isBlank()) {
            String deleteApi = minerUProperties.getBaseUrl() + minerUProperties.getDeletePathPrefix() + file.getMinerId();
            try {
                new org.springframework.web.client.RestTemplate().delete(deleteApi);
                log.info("删除文件 ID={} 的 MinerU 远端文件成功", id);
            } catch (Exception e) {
                log.warn("删除文件 ID={} 的 MinerU 远端文件失败: {}", id, e.getMessage());
                // 远端文件删除失败不影响本地清理
            }
        }

        // 4. 删除 MinIO 上对象
        java.util.List<String> urls = java.util.Arrays.asList(
                file.getFilePath(),
                file.getPdfLayoutPath(),
                file.getContentBlockPath(),
                file.getEnhanceLayoutPath(),
                file.getContentListPath(),
                file.getMarkdownPath(),
                file.getGraphmlPath()
        );
        for (String url : urls) {
            if (url != null && !url.isBlank()) {
                try {
                    minioService.deleteObjectByUrl(url);
                } catch (Exception e) {
                    log.warn("删除文件 ID={} 的 MinIO 对象失败: {}, url={}", id, e.getMessage(), url);
                    // 记录日志，继续删除其他文件
                }
            }
        }

        // 5. 删除数据库文件记录
        knowledgeFileMapper.deleteById(id);
        log.info("成功删除知识库文件 ID={}", id);
        return true;
    }

    @Override
    public java.util.List<KnowledgeFileDto> getFiles(Long knowledgeBaseId) {
        java.util.List<CsKnowledgeFile> list = knowledgeFileMapper.selectByKnowledgeBaseId(knowledgeBaseId);
        java.util.List<KnowledgeFileDto> result = new java.util.ArrayList<>();
        for (CsKnowledgeFile item : list) {
            KnowledgeFileDto dto = new KnowledgeFileDto();
            BeanUtils.copyProperties(item, dto);
            result.add(dto);
        }
        return result;
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public String updateGraphmlPath(Long id, String graphmlPath) {
        if (id == null) {
            return "文件ID不能为空";
        }
        if (graphmlPath == null || graphmlPath.isBlank()) {
            return "graphmlPath不能为空";
        }
        CsKnowledgeFile file = knowledgeFileMapper.selectById(id);
        if (file == null) {
            return "记录不存在";
        }
        knowledgeFileMapper.updateGraphmlPath(id, graphmlPath);
        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KnowledgeFileDto uploadManualKnowledgeFile(Long knowledgeBaseId,
                                                      MultipartFile sourceFile,
                                                      MultipartFile contentListFile,
                                                      MultipartFile markdownFile) throws Exception {
        if (knowledgeBaseId == null) {
            throw new IllegalArgumentException("knowledgeBaseId 不能为空");
        }
        if (sourceFile == null || sourceFile.isEmpty()) {
            throw new IllegalArgumentException("原文件不能为空");
        }

        // 1) 上传原文件到 knowledge_file/source_file 目录（沿用现有方法）
        String sourceUrl = minioService.uploadKnowledgeFile(sourceFile);

        // 2) 生成 uuid 作为 miner_id
        String minerId = java.util.UUID.randomUUID().toString();

        // 3) 将 content_list 和 markdown 文件上传到 knowledge_file/miner_file/<uuid>/
        String contentListUrl = null;
        String markdownUrl = null;
        if (contentListFile != null && !contentListFile.isEmpty()) {
            String dir = "knowledge_file/miner_file/" + minerId;
            contentListUrl = minioService.uploadFile(contentListFile, dir);
        }
        if (markdownFile != null && !markdownFile.isEmpty()) {
            String dir = "knowledge_file/miner_file/" + minerId;
            markdownUrl = minioService.uploadFile(markdownFile, dir);
        }

        // 4) 计算文件大小（KB，保留两位小数）
        double sizeKb = sourceFile.getSize() / 1024.0;
        java.math.BigDecimal bd = new java.math.BigDecimal(sizeKb).setScale(2, java.math.RoundingMode.HALF_UP);

        // 5) 入库，仅设置指定字段，其它置为 null
        CsKnowledgeFile record = new CsKnowledgeFile();
        record.setKnowledgeBaseId(knowledgeBaseId);
        record.setFileName(sourceFile.getOriginalFilename());
        record.setFilePath(sourceUrl);
        record.setFileSize(bd.doubleValue());
        record.setCreateTime(java.time.LocalDateTime.now());
        record.setMinerId(minerId);
        record.setContentListPath(contentListUrl);
        record.setMarkdownPath(markdownUrl);
        record.setNeo4jStatus(0);
        // 其他字段保持为 null
        knowledgeFileMapper.insert(record);
        KnowledgeFileDto dto = new KnowledgeFileDto();
        org.springframework.beans.BeanUtils.copyProperties(record, dto);
        return dto;
    }

    /**
     * 将 markdown 中相对图片路径（如 images/xxx.jpg 或 ./images/xxx.png）重写为完整外网地址。
     * 规则：相对路径前缀为 images/（或 ./images/、../images/），重写为 baseUrl + "/images/" + 文件名部分。
     */
    private String rewriteMarkdownImageUrls(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return markdown;
        }
        String baseUrl = minerUProperties.getBaseUrl();
        if (baseUrl == null || baseUrl.isBlank()) {
            return markdown;
        }
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        final String imageHostPrefix = baseUrl + "/images/";

        Pattern pattern = Pattern.compile("!\\[[^\\]]*\\]\\(([^)\\s]+)\\)");
        Matcher matcher = pattern.matcher(markdown);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String originalUrl = matcher.group(1);
            String lower = originalUrl.toLowerCase();
            // 跳过已是绝对或 data URI 的链接
            if (lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("data:")) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group()));
                continue;
            }

            String normalized = originalUrl;
            // 规范化前缀 ./ 或 ../
            while (normalized.startsWith("./")) {
                normalized = normalized.substring(2);
            }
            while (normalized.startsWith("../")) {
                normalized = normalized.substring(3);
            }

            if (normalized.startsWith("images/")) {
                String suffix = normalized.substring("images/".length());
                String replaced = matcher.group().replace(originalUrl, imageHostPrefix + suffix);
                matcher.appendReplacement(sb, Matcher.quoteReplacement(replaced));
            } else {
                // 非 images/ 前缀的相对路径保持不变
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group()));
            }
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
} 