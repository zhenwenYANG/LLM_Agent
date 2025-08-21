package com.llm.nlp.service.integrity.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.llm.nlp.config.LightragProperties;
import com.llm.nlp.dto.integrity.KbFileUserDto;
import com.llm.nlp.mapper.integrity.CsKnowledgeFileMapper;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.URL;
import java.time.Duration;

/**
 * *******************************弃用******************************************
 * *****************************************************************************
 * *****************************************************************************
 * *****************************************************************************
 * *****************************************************************************
 * *****************************************************************************
 * *****************************************************************************
 * *****************************************************************************
 * *****************************************************************************
 * 定时扫描：将已有 markdown 上传到 Lightrag，轮询获取 graph_content，回填 graphml_path。
 */
//@Component
public class LightragGraphScheduler {

    private static final Logger log = LoggerFactory.getLogger(LightragGraphScheduler.class);

    @Resource
    private CsKnowledgeFileMapper knowledgeFileMapper;

    @Resource
    private LightragProperties lightragProperties;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    // 每30s执行一次
//    @Scheduled(fixedDelay = 30000L)
    public void run() {
        java.time.LocalDateTime threshold = java.time.LocalDateTime.now().minusHours(1);
        KbFileUserDto pending = knowledgeFileMapper.selectNeedGraphByMarkdown(threshold);
        if (pending == null) {
            return;
        }

        try {
            String trackId;
            // 如果 graphml_path 已经是 track_id，直接使用，不要重复上传
            if (pending.getGraphmlPath() != null && pending.getGraphmlPath().startsWith("upload_")) {
                trackId = pending.getGraphmlPath();
            } else {
                trackId = uploadMarkdown(pending.getUserId(), pending.getMarkdownPath());
                // 拿到 track_id 后先写入 graphml_path
                if (trackId != null && !trackId.isBlank()) {
                    knowledgeFileMapper.updateGraphmlPath(pending.getFileId(), trackId);
                }
            }
            if (trackId == null) {
                return;
            }
            String graphUrl = pollTrackForGraph(trackId, Duration.ofMinutes(1));
            if (graphUrl != null && !graphUrl.isBlank()) {
                knowledgeFileMapper.updateGraphmlPath(pending.getFileId(), graphUrl);
            }
        } catch (Exception ex) {
            log.warn("lightrag job failed for file {}: {}", pending.getFileId(), ex.getMessage());
        }
    }

    private String uploadMarkdown(Long userId, String markdownUrl) throws Exception {
        URL url = new URL(markdownUrl);
        byte[] data;
        try (java.io.InputStream in = url.openStream()) {
            data = in.readAllBytes();
        }
        ByteArrayResource fileResource = new ByteArrayResource(data) {
            @Override
            public String getFilename() {
                return "source.md";
            }
        };

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", fileResource);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        HttpEntity<MultiValueMap<String, Object>> req = new HttpEntity<>(body, headers);
        URI uri = URI.create(lightragProperties.getBaseUrl() + lightragProperties.getUploadPath()
                + "?workspace=" + userId + "&force_new=false");

        ResponseEntity<String> resp = restTemplate.postForEntity(uri, req, String.class);
        if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
            return null;
        }
        JsonNode root = objectMapper.readTree(resp.getBody());
        return root.has("track_id") ? root.get("track_id").asText() : null;
    }

    private String pollTrackForGraph(String trackId, Duration timeout) throws Exception {
        long deadline = System.currentTimeMillis() + timeout.toMillis();
        String trackUrlPrefix = lightragProperties.getBaseUrl() + lightragProperties.getTrackStatusPrefix();
        while (System.currentTimeMillis() < deadline) {
            String url = trackUrlPrefix + trackId;
            String resp = restTemplate.getForObject(url, String.class);
            if (resp != null) {
                JsonNode root = objectMapper.readTree(resp);
                if (root.has("graph_content") && !root.get("graph_content").isNull()) {
                    String graph = root.get("graph_content").asText();
                    if (graph != null && !graph.isBlank()) {
                        return graph;
                    }
                }
            }
            Thread.sleep(3000L);
        }
        return null;
    }
}