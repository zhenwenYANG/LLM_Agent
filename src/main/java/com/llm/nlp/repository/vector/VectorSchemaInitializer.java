package com.llm.nlp.repository.vector;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

@Component
@ConditionalOnProperty(prefix = "vector.schema", name = "auto", havingValue = "true", matchIfMissing = true)
public class VectorSchemaInitializer {

	private final JdbcTemplate jdbcTemplate;

	@Value("${vector.embedding.dimension:1024}")
	private int embeddingDimension;

	public VectorSchemaInitializer(JdbcTemplate vectorJdbcTemplate) {
		this.jdbcTemplate = vectorJdbcTemplate;
	}

	@PostConstruct
	public void init() {
		// Enable extension
		jdbcTemplate.execute("CREATE EXTENSION IF NOT EXISTS vector");

		// Create table only if not exists
		jdbcTemplate.execute("""
			CREATE TABLE IF NOT EXISTS kb_md_chunk (
			  id                 BIGSERIAL PRIMARY KEY,
			  knowledge_base_id  BIGINT       NOT NULL,
			  knowledge_file_id  BIGINT       NOT NULL,
			  chunk_index        INT          NOT NULL,
			  content_md         TEXT         NOT NULL,
			  content_text       TEXT         NOT NULL,
			  token_count        INT          NOT NULL DEFAULT 0,
			  embedding          vector(%d)   NOT NULL,
			  created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW()
			)
		""".formatted(embeddingDimension));

		jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_md_chunk_file ON kb_md_chunk(knowledge_file_id)");
		jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_md_chunk_kb ON kb_md_chunk(knowledge_base_id)");
		// IVFFLAT index for cosine similarity
		jdbcTemplate.execute("CREATE INDEX IF NOT EXISTS idx_md_chunk_embedding_ivfflat ON kb_md_chunk USING ivfflat (embedding vector_cosine_ops) WITH (lists = 100)");
	}
}