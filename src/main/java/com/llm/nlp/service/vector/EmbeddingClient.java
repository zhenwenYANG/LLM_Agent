package com.llm.nlp.service.vector;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

/**
 * Embedding client abstraction. Implemented via HTTP JSON API.
 */
@Component
public class EmbeddingClient {

	@Value("${vector.embedding.dimension:1024}")
	private int dimension;

	@Value("${vector.embedding.endpoint}")
	private String endpoint;

	@Value("${vector.embedding.api-key:}")
	private String apiKey;

	@Value("${vector.embedding.timeout-ms:10000}")
	private int timeoutMs;

	private final HttpClient httpClient = HttpClient.newBuilder().build();
	private final ObjectMapper mapper = new ObjectMapper();
	private static final Logger log = LoggerFactory.getLogger(EmbeddingClient.class);

	public float[] embed(String text) {
		try {
			JsonNode req = mapper.createObjectNode()
					.put("model", "text-embedding-v4")
					.put("input", text)
					.put("dimensions", dimension);
			HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(endpoint))
					.timeout(Duration.ofMillis(timeoutMs))
					.header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
					.POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(req), StandardCharsets.UTF_8));
			if (apiKey != null && !apiKey.isBlank()) {
				builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey);
			}
			HttpResponse<String> resp = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
			if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
				throw new IllegalStateException("Embedding API error status=" + resp.statusCode() + ": " + resp.body());
			}
			JsonNode root = mapper.readTree(resp.body());
			float[] parsed = parseEmbeddingFlexible(root);
			if (parsed == null) {
				throw new IllegalStateException("Cannot parse embedding from response: " + resp.body());
			}
			return alignDimension(parsed, dimension);
		} catch (Exception ex) {
			log.error("Embedding request failed: {}", ex.getMessage());
			throw new RuntimeException("Embedding request failed", ex);
		}
	}

	private float[] parseEmbeddingFlexible(JsonNode root) {
		// OpenAI-style: { data: [ { embedding: [...] } ] }
		try {
			JsonNode dataArr = root.get("data");
			if (dataArr != null && dataArr.isArray() && dataArr.size() > 0) {
				JsonNode emb = dataArr.get(0).get("embedding");
				if (emb != null && emb.isArray()) {
					return toFloatArray(emb);
				}
			}
		} catch (Exception ignore) {}

		// Aliyun DashScope-style: { output: { embeddings: [ { embedding: [...] } ] } }
		try {
			JsonNode output = root.get("output");
			if (output != null) {
				JsonNode embs = output.get("embeddings");
				if (embs != null && embs.isArray() && embs.size() > 0) {
					JsonNode emb = embs.get(0).get("embedding");
					if (emb != null && emb.isArray()) {
						return toFloatArray(emb);
					}
				}
			}
		} catch (Exception ignore) {}

		// Flat: { embedding: [...] }
		try {
			JsonNode emb = root.get("embedding");
			if (emb != null && emb.isArray()) {
				return toFloatArray(emb);
			}
		} catch (Exception ignore) {}

		return null;
	}

	private float[] toFloatArray(JsonNode arr) {
		int n = arr.size();
		float[] v = new float[n];
		for (int i = 0; i < n; i++) {
			v[i] = (float) arr.get(i).asDouble();
		}
		return v;
	}

	private float[] alignDimension(float[] src, int dim) {
		if (src.length == dim) return src;
		float[] v = new float[dim];
		System.arraycopy(src, 0, v, 0, Math.min(src.length, dim));
		return v;
	}
}


