package com.llm.nlp.service.integrity.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.llm.nlp.dto.integrity.KbFileUserDto;
import com.llm.nlp.mapper.integrity.CsKnowledgeFileMapper;
import com.llm.nlp.service.integrity.MinioService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.URL;
import java.time.LocalDateTime;

/**
 * Scheduled tasks for building and downloading knowledge graph files.
 */
@Slf4j
@Component
public class GraphBuildScheduler {

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Resource
    private CsKnowledgeFileMapper knowledgeFileMapper;
    @Resource
    private MinioService minioService;

    @org.springframework.beans.factory.annotation.Value("${minio.endpoint}")
    private String minioEndpoint;

    @org.springframework.beans.factory.annotation.Value("${minio.bucket}")
    private String minioBucket;

    @Resource
    private com.llm.nlp.config.GraphServiceProperties graphProperties;

    /**
     * Upload contentList + markdown to third-party to build graph. Runs every minute.
     */
    @Scheduled(fixedDelay = 60000L)
    public void uploadForBuild() {
        LocalDateTime threshold = LocalDateTime.now().minusHours(1);
        KbFileUserDto record = knowledgeFileMapper.selectNeedBuildGraph(threshold);
        if (record == null) {
            return;
        }
        try {
            String jobId = postBuildGraph(record.getContentListPath(), record.getMarkdownPath());
            if (jobId != null && !jobId.isBlank()) {
                knowledgeFileMapper.updateGraphmlPath(record.getFileId(), jobId);
            }
        } catch (Exception ex) {
            log.warn("uploadForBuild failed for file {}: {}", record.getFileId(), ex.getMessage());
        }
    }

    /**
     * Poll job result and upload graphml to MinIO. Runs every 30s.
     */
    @Scheduled(fixedDelay = 30000L)
    public void downloadAndStoreGraph() {
        LocalDateTime threshold = LocalDateTime.now().minusHours(1);
        KbFileUserDto record = knowledgeFileMapper.selectNeedDownloadGraph(threshold);
        if (record == null) {
            return;
        }
        String jobId = record.getGraphmlPath();
        try {
            byte[] xmlBytes = getGraphmlContent(jobId);
            if (xmlBytes == null || xmlBytes.length == 0) {
                return; // still pending
            }
            String objectName = "knowledge_file/graph_file/" + record.getUserId() + "/" + jobId + ".graphml";
            String minioUrl = minioService.uploadBytes(xmlBytes, objectName, "application/xml");
            knowledgeFileMapper.updateGraphmlPath(record.getFileId(), minioUrl);
        } catch (Exception ex) {
            log.warn("downloadAndStoreGraph failed for file {}: {}", record.getFileId(), ex.getMessage());
        }
    }

    private String postBuildGraph(String contentListUrl, String markdownUrl) throws Exception {
        byte[] contentListBytes = readBytesFromUrl(resolveUrl(contentListUrl));
        byte[] markdownBytes = readBytesFromUrl(resolveUrl(markdownUrl));
        if (contentListBytes == null || markdownBytes == null) {
            return null;
        }
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("json_file", buildResource(contentListBytes, extractFilename(contentListUrl, "content_list.json")));
        body.add("md_file", buildResource(markdownBytes, extractFilename(markdownUrl, "source.md")));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        HttpEntity<MultiValueMap<String, Object>> req = new HttpEntity<>(body, headers);
        URI uri = URI.create(graphProperties.getBaseUrl() + graphProperties.getBuildPath());
        String resp = restTemplate.postForObject(uri, req, String.class);
        if (resp == null) {
            return null;
        }
        JsonNode root = objectMapper.readTree(resp);
        return root.has("job_id") ? root.get("job_id").asText() : null;
    }

    private byte[] getGraphmlContent(String jobId) {
        try {
            String url = graphProperties.getBaseUrl() + graphProperties.getGraphmlPrefix() + jobId;
            String resp = restTemplate.getForObject(url, String.class);
            if (resp == null || !resp.trim().startsWith("<")) {
                return null; // still processing
            }
            return resp.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception ex) {
            log.debug("getGraphmlContent error: {}", ex.getMessage());
            return null;
        }
    }

    private byte[] readBytesFromUrl(String urlStr) throws Exception {
        URL url = new URL(urlStr);
        try (java.io.InputStream in = url.openStream()) {
            return in.readAllBytes();
        }
    }

    private ByteArrayResource buildResource(byte[] data, String filename) {
        return new ByteArrayResource(data) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
    }

    private String extractFilename(String url, String fallback) {
        if (url == null || url.isBlank()) {
            return fallback;
        }
        int idx = url.lastIndexOf('/') + 1;
        if (idx <= 0 || idx >= url.length()) {
            return fallback;
        }
        return url.substring(idx);
    }

    /**
     * Ensure the given path is transformed into a downloadable absolute url.
     */
    private String resolveUrl(String path) {
        if (path == null || path.isBlank()) {
            return path;
        }
        String lower = path.toLowerCase();
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return path;
        }
        // remove leading '/'
        String clean = path.startsWith("/") ? path.substring(1) : path;
        return minioEndpoint + "/" + minioBucket + "/" + clean;
    }
}
