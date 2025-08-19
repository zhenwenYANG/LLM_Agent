package com.llm.nlp.service.vector;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Component
public class ReRankClient {

    private static final Logger log = LoggerFactory.getLogger(ReRankClient.class);
    private static final ObjectMapper mapper = new ObjectMapper();
    private static HttpClient httpClient = HttpClient.newBuilder().build();

    private static String openAICompatRerank;   // .../compatible-mode/v1/rerank
    private static String dashscopeNativeRerank; // .../api/v1/services/rerank
    private static String customEndpoint;        // optional
    private static String model;
    private static String apiKey;
    private static int timeoutMs;

    public ReRankClient(
            @Value("${vector.embedding.endpoint}") String embEndpoint,
            @Value("${vector.embedding.api-key}") String key,
            @Value("${vector.embedding.timeout-ms:10000}") int tmo,
            @Value("${vector.rerank.endpoint:}") String custom,
            @Value("${vector.rerank.model:gte-rerank-v2}") String mdl
    ) {
        apiKey = key;
        timeoutMs = tmo;
        customEndpoint = (custom == null || custom.isBlank()) ? null : custom.trim();
        model = (mdl == null || mdl.isBlank()) ? "gte-rerank-v2" : mdl.trim();
        // derive endpoints
        if (embEndpoint != null && embEndpoint.contains("/v1/")) {
            openAICompatRerank = embEndpoint.substring(0, embEndpoint.indexOf("/v1/")) + "/v1/rerank";
        } else {
            openAICompatRerank = embEndpoint + "/v1/rerank";
        }
        String base = embEndpoint;
        int cut = embEndpoint.indexOf("/compatible-mode");
        if (cut > 0) base = embEndpoint.substring(0, cut);
        dashscopeNativeRerank = base + "/api/v1/services/rerank/text-rerank/text-rerank";
    }

    public static List<Double> rerank(String query, List<String> passages) {
        List<Double> scores;
        if (customEndpoint != null) {
            if (customEndpoint.contains("/compatible-mode/") || customEndpoint.endsWith("/v1/rerank")) {
                scores = tryOpenAICompat(query, passages, customEndpoint);
            } else {
                scores = tryDashscopeNative(query, passages, customEndpoint);
            }
            if (scores != null && !scores.isEmpty()) return scores;
            log.warn("rerank: custom endpoint returned no scores, falling back to derived endpoints");
        }
        scores = tryOpenAICompat(query, passages, openAICompatRerank);
        if (scores == null || scores.isEmpty()) {
            log.warn("rerank: OpenAI-compatible path returned no scores, falling back to DashScope native api");
            scores = tryDashscopeNative(query, passages, dashscopeNativeRerank);
        }
        if (scores == null || scores.isEmpty()) {
            log.error("rerank: both paths returned no scores");
        }
        return scores;
    }

    private static List<Double> tryOpenAICompat(String query, List<String> passages, String endpoint) {
        try {
            ObjectNode root = mapper.createObjectNode();
            root.put("model", model);
            root.put("query", query);
            root.set("documents", mapper.valueToTree(passages));
            root.put("top_n", Math.min(100, passages.size()));
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(root), StandardCharsets.UTF_8));
            if (apiKey != null && !apiKey.isBlank()) b.header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey);
            HttpResponse<String> resp = httpClient.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                log.error("rerank compat status={} body={} path={}", resp.statusCode(), resp.body(), endpoint);
                return null;
            }
            JsonNode json = mapper.readTree(resp.body());
            List<Double> scores = new ArrayList<>();
            JsonNode data = json.get("data");
            if (data != null && data.isArray()) {
                for (JsonNode it : data) {
                    JsonNode s = it.get("relevance_score");
                    scores.add(s == null ? null : s.asDouble());
                }
                return scores;
            }
            JsonNode results = json.get("results");
            if (results != null && results.isArray()) {
                for (JsonNode it : results) {
                    JsonNode s = it.get("score");
                    scores.add(s == null ? null : s.asDouble());
                }
                return scores;
            }
            return null;
        } catch (Exception e) {
            log.error("rerank compat error: {}", e.getMessage());
            return null;
        }
    }

    private static List<Double> tryDashscopeNative(String query, List<String> passages, String endpoint) {
        try {
            ObjectNode input = mapper.createObjectNode();
            input.put("query", query);
            // DashScope 原生要求 documents 为字符串数组
            input.set("documents", mapper.valueToTree(passages));
            ObjectNode root = mapper.createObjectNode();
            root.put("model", model);
            root.set("input", input);
            ObjectNode params = mapper.createObjectNode();
            params.put("top_n", Math.min(100, passages.size()));
            root.set("parameters", params);
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(endpoint))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(root), StandardCharsets.UTF_8));
            if (apiKey != null && !apiKey.isBlank()) b.header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey);
            HttpResponse<String> resp = httpClient.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
                log.error("rerank native status={} body={} path={}", resp.statusCode(), resp.body(), endpoint);
                return null;
            }
            JsonNode json = mapper.readTree(resp.body());
            List<Double> scores = new ArrayList<>();
            JsonNode output = json.get("output");
            if (output != null) {
                JsonNode results = output.get("results");
                if (results != null && results.isArray()) {
                    for (JsonNode it : results) {
                        JsonNode s = it.get("relevance_score");
                        scores.add(s == null ? null : s.asDouble());
                    }
                    return scores;
                }
            }
            return null;
        } catch (Exception e) {
            log.error("rerank native error: {}", e.getMessage());
            return null;
        }
    }
}