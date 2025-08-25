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
            // Store under {userId}/{jobId}/graph_chunk_entity_relation.graphml (jobId acts as uuid directory)
            String objectName = "knowledge_file/graph_file/" + record.getUserId() + "/" + jobId + "/graph_chunk_entity_relation.graphml";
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

    /**
     * Download graphml bytes from graph service. The service may return the XML in UTF-16 encoding
     * which contains NUL (0x00) bytes when interpreted as UTF-8. To avoid uploading a broken file
     * we always fetch the raw bytes and, if necessary, convert UTF-16 (LE/BE) to standard UTF-8.
     *
     * @param jobId build job id
     * @return graphml content encoded in UTF-8, or {@code null} if the job is still processing or
     *         any error occurs
     */
    private byte[] getGraphmlContent(String jobId) {
        try {
            String url = graphProperties.getBaseUrl() + graphProperties.getGraphmlPrefix() + jobId;

            // 1. Fetch raw bytes directly to avoid premature charset decoding
            byte[] respBytes = restTemplate.getForObject(url, byte[].class);
            if (respBytes == null || respBytes.length == 0) {
                return null; // still processing or empty
            }

            // 2. A quick “pending” safeguard – many services respond with plain text when job not ready
            String head = new String(respBytes, 0, Math.min(respBytes.length, 32), java.nio.charset.StandardCharsets.UTF_8).trim();
            if (!head.startsWith("<")) {
                // Probably still in queue (e.g. returns "pending")
                return null;
            }

            // 3. Detect UTF-16 BOM and convert to UTF-8 to get rid of embedded NUL bytes
            if (respBytes.length >= 2) {
                byte b0 = respBytes[0];
                byte b1 = respBytes[1];
                if (b0 == (byte) 0xFE && b1 == (byte) 0xFF) { // UTF-16 BE
                    String xml = new String(respBytes, java.nio.charset.StandardCharsets.UTF_16BE);
                    return xml.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                }
                if (b0 == (byte) 0xFF && b1 == (byte) 0xFE) { // UTF-16 LE
                    String xml = new String(respBytes, java.nio.charset.StandardCharsets.UTF_16LE);
                    return xml.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                }
            }

            // 4. Assume bytes are already UTF-8 – sanitize and upload
            return sanitizeXml(respBytes);
        } catch (Exception ex) {
            log.debug("getGraphmlContent error: {}", ex.getMessage());
            return null;
        }
    }

    /**
     * Remove characters that are not allowed in XML 1.0: all control chars below 0x20 except
     * TAB(0x09), LF(0x0A) and CR(0x0D). Also strips the NUL(0x00) byte which is the main cause
     * of "Char 0x0 out of allowed range" browser error.
     */
    private byte[] sanitizeXml(byte[] utf8Bytes) {
        if (utf8Bytes == null || utf8Bytes.length == 0) return utf8Bytes;
        int len = utf8Bytes.length;
        byte[] buf = new byte[len];
        int pos = 0;
        for (byte b : utf8Bytes) {
            int v = b & 0xFF;
            if (v == 0x09 || v == 0x0A || v == 0x0D || v >= 0x20) {
                buf[pos++] = b;
            }
        }
        if (pos == len) {
            return utf8Bytes; // nothing removed
        }
        return java.util.Arrays.copyOf(buf, pos);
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
