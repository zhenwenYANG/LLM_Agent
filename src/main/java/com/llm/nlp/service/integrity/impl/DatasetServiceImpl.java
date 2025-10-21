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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
        // 每次先同步远端，再从本地读取
        refreshFromRemote(knowledgeBaseId, fileId);
        return datasetMapper.selectList(knowledgeBaseId, fileId, null, null);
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
            List<CsDataset> results = new ArrayList<>();
            for (JsonNode item : iterableItems(root)) {
                try {
                    CsDataset ds = convertNodeToEntity(item, knowledgeBaseId, fileId);
                    // 确保 datasetId 不为空（数据库列为 NOT NULL）。
                    if (ds.getDatasetId() == null || ds.getDatasetId().isBlank()) {
                        ds.setDatasetId(generateDeterministicDatasetId(knowledgeBaseId, fileId, ds.getQuestion(), ds.getAnswer()));
                    }
                    datasetMapper.upsert(ds);
                    results.add(ds);
                } catch (Exception perItemEx) {
                    log.warn("skip bad dataset item: kbId={}, fileId={}, err={}", knowledgeBaseId, fileId, perItemEx.getMessage());
                }
            }
            // 若未找到可迭代的数组且 root 看起来像单对象，尝试单对象导入
            if (results.isEmpty() && looksLikeSingleItem(root)) {
                try {
                    CsDataset ds = convertNodeToEntity(root, knowledgeBaseId, fileId);
                    if (ds.getDatasetId() == null || ds.getDatasetId().isBlank()) {
                        ds.setDatasetId(generateDeterministicDatasetId(knowledgeBaseId, fileId, ds.getQuestion(), ds.getAnswer()));
                    }
                    datasetMapper.upsert(ds);
                    results.add(ds);
                } catch (Exception perItemEx) {
                    log.warn("skip single-object dataset item: kbId={}, fileId={}, err={}", knowledgeBaseId, fileId, perItemEx.getMessage());
                }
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
        // 每次先同步远端，再从本地分页查询
        refreshFromRemote(knowledgeBaseId, fileId);
        int total = datasetMapper.count(knowledgeBaseId, fileId);

        List<CsDataset> items = datasetMapper.selectList(knowledgeBaseId, fileId, offset, safeSize);
        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("total", total);
        result.put("page", safePage);
        result.put("pageSize", safeSize);
        result.put("items", items);
        return result;
    }

    @Override
    @Transactional
    public boolean updateQuestionAndAnswer(Long id, String question, String answer) {
        try {
            String q = question == null ? "" : question;
            String a = answer == null ? "" : answer;
            String qh = sha256Hex(q);
            String ah = sha256Hex(a);
            int updated = datasetMapper.updateQuestionAnswerWithHash(id, question, answer, qh, ah);
            if (updated > 0) return true;
            return false;
        } catch (Exception e) {
            // 某些库使用了 STORED 生成列，禁止手动写入哈希；降级只更新 question/answer。
            log.warn("updateQuestionAndAnswer fallback without hashes, id={}, err={}", id, e.getMessage());
            try {
                int updated = datasetMapper.updateQuestionAnswerOnly(id, question, answer);
                return updated > 0;
            } catch (Exception e2) {
                log.error("updateQuestionAndAnswer failed, id={}, err={}", id, e2.getMessage(), e2);
                return false;
            }
        }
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
            String normalized = iso.trim().replace("Z", "");
            // 尝试常见格式：yyyy-MM-dd'T'HH:mm:ss[.SSS]
            if (normalized.length() >= 19) {
                String base = normalized.substring(0, 19);
                return LocalDateTime.parse(base, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"));
            }
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    private Iterable<JsonNode> iterableItems(JsonNode root) {
        JsonNode candidate = null;
        if (root == null) return List.of();
        if (root.isArray()) return root;
        // 优先 data 下的常见字段
        JsonNode data = root.path("data");
        if (data != null && !data.isMissingNode()) {
            if (data.isArray()) return data;
            candidate = firstArray(data, "items", "list", "records", "data");
            if (candidate != null) return candidate;
        }
        // 根下的常见字段
        candidate = firstArray(root, "items", "list", "records", "data");
        if (candidate != null) return candidate;
        return List.of();
    }

    private JsonNode firstArray(JsonNode node, String... keys) {
        for (String k : keys) {
            JsonNode n = node.path(k);
            if (n != null && !n.isMissingNode() && n.isArray()) {
                return n;
            }
        }
        return null;
    }

    private boolean looksLikeSingleItem(JsonNode node) {
        if (node == null || !node.isObject()) return false;
        // 粗略判断：含有 question 或 answer 字段
        return node.has("question") || node.has("answer");
    }

    private String generateDeterministicDatasetId(Long knowledgeBaseId, Long fileId, String question, String answer) {
        try {
            String base = String.valueOf(knowledgeBaseId) + "|" + String.valueOf(fileId) + "|" + (question == null ? "" : question) + "|" + (answer == null ? "" : answer);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(base.getBytes(StandardCharsets.UTF_8));
            return toHex(hash);
        } catch (Exception e) {
            // 退化：使用简单拼接作为兜底，避免 NOT NULL 失败
            return String.valueOf(knowledgeBaseId) + "-" + String.valueOf(fileId) + "-" + Math.abs((question + "|" + answer).hashCode());
        }
    }

    private String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit((b & 0xF), 16));
        }
        return sb.toString();
    }

    private String sha256Hex(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return toHex(digest.digest((text == null ? "" : text).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return null;
        }
    }
}


