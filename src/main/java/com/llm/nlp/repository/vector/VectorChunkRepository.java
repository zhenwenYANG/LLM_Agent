package com.llm.nlp.repository.vector;

import com.pgvector.PGvector;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

@Repository
public class VectorChunkRepository {

	private final JdbcTemplate jdbcTemplate;

	public record ChunkRow(Long knowledgeBaseId,
	                      Long knowledgeFileId,
	                      Integer chunkIndex,
	                      String contentMd,
	                      String contentText,
	                      Integer tokenCount,
	                      float[] embedding) {}

	public record SearchResult(Long id,
	                          Long knowledgeFileId,
	                          Integer chunkIndex,
	                          String contentText,
	                          double distance,
	                          Double rerankScore) {}

	public VectorChunkRepository(JdbcTemplate vectorJdbcTemplate) {
		this.jdbcTemplate = vectorJdbcTemplate;
	}

	public void upsertChunks(List<ChunkRow> rows) {
		String sql = "INSERT INTO kb_md_chunk (knowledge_base_id, knowledge_file_id, chunk_index, content_md, content_text, token_count, embedding) " +
				"VALUES (?, ?, ?, ?, ?, ?, ?)";
		jdbcTemplate.batchUpdate(sql, new BatchPreparedStatementSetter() {
			@Override
			public void setValues(PreparedStatement ps, int i) throws SQLException {
				ChunkRow r = rows.get(i);
				ps.setLong(1, r.knowledgeBaseId());
				ps.setLong(2, r.knowledgeFileId());
				ps.setInt(3, r.chunkIndex());
				ps.setString(4, r.contentMd());
				ps.setString(5, r.contentText());
				ps.setInt(6, r.tokenCount());
				ps.setObject(7, new PGvector(r.embedding()));
			}

			@Override
			public int getBatchSize() {
				return rows.size();
			}
		});
	}


	public List<SearchResult> searchTopK(long knowledgeBaseId, float[] queryEmbedding, int topK) {
		String sql = "SELECT id, knowledge_file_id, chunk_index, content_text, (1 - (embedding <#> ?)) AS distance " +
				"FROM kb_md_chunk WHERE knowledge_base_id = ? ORDER BY embedding <#> ? LIMIT ?";
		return jdbcTemplate.query(sql, ps -> {
			ps.setObject(1, new PGvector(queryEmbedding));
			ps.setLong(2, knowledgeBaseId);
			ps.setObject(3, new PGvector(queryEmbedding));
			ps.setInt(4, topK);
		}, (rs, i) -> new SearchResult(
				rs.getLong("id"),
				rs.getLong("knowledge_file_id"),
				rs.getInt("chunk_index"),
				rs.getString("content_text"),
				rs.getDouble("distance"),
				null
		));
	}

	public List<SearchResult> searchTopKByFileId(long knowledgeFileId, float[] queryEmbedding, int topK) {
		String sql = "SELECT id, knowledge_file_id, chunk_index, content_text, (1 - (embedding <#> ?)) AS distance " +
				"FROM kb_md_chunk WHERE knowledge_file_id = ? ORDER BY embedding <#> ? LIMIT ?";
		return jdbcTemplate.query(sql, ps -> {
			ps.setObject(1, new PGvector(queryEmbedding));
			ps.setLong(2, knowledgeFileId);
			ps.setObject(3, new PGvector(queryEmbedding));
			ps.setInt(4, topK);
		}, (rs, i) -> new SearchResult(
				rs.getLong("id"),
				rs.getLong("knowledge_file_id"),
				rs.getInt("chunk_index"),
				rs.getString("content_text"),
				rs.getDouble("distance"),
				null
		));
	}

	public List<Integer> searchTop1ByFileId(Long fileId) {
		String sql = "SELECT 1 FROM kb_md_chunk WHERE knowledge_file_id = ? LIMIT 1";
		return jdbcTemplate.query(sql, ps -> ps.setLong(1, fileId), (rs, i) -> 1);
	}

	/**
	 * 根据知识文件ID删除向量数据
	 * @param knowledgeFileId 知识文件ID
	 * @return 删除的记录数
	 */
	public int deleteByKnowledgeFileId(Long knowledgeFileId) {
		String sql = "DELETE FROM kb_md_chunk WHERE knowledge_file_id = ?";
		return jdbcTemplate.update(sql, knowledgeFileId);
	}
}