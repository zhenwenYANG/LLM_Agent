package com.llm.nlp.service.integrity.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.llm.nlp.entity.integrity.CsDataset;
import com.llm.nlp.mapper.integrity.CsDatasetMapper;
import com.llm.nlp.service.integrity.DatasetService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class DatasetServiceImpl implements DatasetService {

    @Resource
    private CsDatasetMapper datasetMapper;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${dataset.remote.base-url:http://36.134.37.53:3000}")
    private String remoteBaseUrl;

    @Override
    public List<CsDataset> listDatasets(Long knowledgeBaseId, Long fileId) {
        List<CsDataset> exists = datasetMapper.selectList(knowledgeBaseId, fileId, null, null);
        if (exists != null && !exists.isEmpty()) {
            return exists;
        }
        return refreshFromRemote(knowledgeBaseId, fileId);
    }

    @Override
    @Transactional
    public List<CsDataset> refreshFromRemote(Long knowledgeBaseId, Long fileId) {
        try {
            String url = remoteBaseUrl + "/api/datasets?page=1&pageSize=999999&knowledgeBase=" + knowledgeBaseId + "&fileName=" + fileId;
            ResponseEntity<String> resp = restTemplate.getForEntity(url, String.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                log.warn("remote dataset api non-2xx or empty body: status={}", resp.getStatusCode());
                return new ArrayList<>();
            }

            JsonNode root = objectMapper.readTree(resp.getBody());
            // 兼容返回数组或带 data 字段
            JsonNode dataNode = root.isArray() ? root : root.path("data");
            if (dataNode == null || dataNode.isMissingNode()) {
                dataNode = root; // 最后再试一次
            }

            List<CsDataset> results = new ArrayList<>();
            if (dataNode.isArray()) {
                for (JsonNode item : dataNode) {
                    CsDataset ds = convertNodeToEntity(item, knowledgeBaseId, fileId);
                    datasetMapper.upsert(ds);
                    results.add(ds);
                }
            } else {
                // 单对象
                CsDataset ds = convertNodeToEntity(dataNode, knowledgeBaseId, fileId);
                datasetMapper.upsert(ds);
                results.add(ds);
            }

            return results;
        } catch (Exception e) {
            log.error("refreshFromRemote error, kbId={}, fileId={}, err={}", knowledgeBaseId, fileId, e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    @Override
    public java.util.Map<String, Object> listDatasets(Long knowledgeBaseId, Long fileId, int page, int pageSize) {
        int safePage = page;
        int safeSize = pageSize;
        int offset = (safePage - 1) * safeSize;

        int total = datasetMapper.count(knowledgeBaseId, fileId);
        if (total == 0) {
            // 本地没有数据时，进行一次全量同步，然后再从本地分页
            refreshFromRemote(knowledgeBaseId, fileId);
            total = datasetMapper.count(knowledgeBaseId, fileId);
        }

        List<CsDataset> items = datasetMapper.selectList(knowledgeBaseId, fileId, offset, safeSize);
        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("total", total);
        result.put("page", safePage);
        result.put("pageSize", safeSize);
        result.put("items", items);
        return result;
    }

    private CsDataset convertNodeToEntity(JsonNode node, Long knowledgeBaseId, Long fileId) {
        CsDataset ds = new CsDataset();
        ds.setKnowledgeBaseId(knowledgeBaseId);
        ds.setFileId(fileId);
        ds.setDatasetId(text(node, "id"));
        ds.setProjectId(text(node, "projectId"));
        ds.setQuestion(text(node, "question"));
        ds.setAnswer(text(node, "answer"));
        ds.setCot(text(node, "cot"));
        ds.setQuestionLabel(text(node, "questionLabel"));
        ds.setChunkName(text(node, "chunkName"));
        ds.setChunkContent(text(node, "chunkContent"));
        ds.setModel(text(node, "model"));
        ds.setConfirmed(bool(node, "confirmed"));
        ds.setScore(doubleVal(node, "score"));
        ds.setTags(text(node, "tags"));
        ds.setNote(text(node, "note"));
        ds.setGraphType(text(node, "graphType"));
        ds.setGenerationSessionId(text(node, "generationSessionId"));
        ds.setType(text(node, "type"));
        ds.setSource(text(node, "source"));
        ds.setDifficulty(intVal(node, "difficulty"));

        // arrays/objects as JSON strings
        ds.setOtherJson(toJson(node.path("other")));
        ds.setEntitiesJson(toJson(node.path("entities")));
        ds.setRelationsJson(toJson(node.path("relations")));
        ds.setKeywordsJson(toJson(node.path("keywords")));

        // timestamps
        ds.setCreateAt(parseDateTime(text(node, "createAt")));
        ds.setUpdateAt(parseDateTime(text(node, "updateAt")));

        ds.setRawJson(node.toString());
        return ds;
    }

    private String text(JsonNode node, String field) {
        JsonNode n = node.path(field);
        return n.isMissingNode() || n.isNull() ? null : n.asText();
    }

    private Boolean bool(JsonNode node, String field) {
        JsonNode n = node.path(field);
        return n.isMissingNode() || n.isNull() ? null : n.asBoolean();
    }

    private Double doubleVal(JsonNode node, String field) {
        JsonNode n = node.path(field);
        return n.isMissingNode() || n.isNull() ? null : n.asDouble();
    }

    private Integer intVal(JsonNode node, String field) {
        JsonNode n = node.path(field);
        return n.isMissingNode() || n.isNull() ? null : n.asInt();
    }

    private String toJson(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull() || (node.isArray() && node.isEmpty())) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(node);
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDateTime parseDateTime(String iso) {
        try {
            if (iso == null || iso.isBlank()) return null;
            // Instant-based ISO
            return LocalDateTime.parse(iso.replace("Z", "").substring(0, 19));
        } catch (Exception e) {
            return null;
        }
    }
}


