package com.bo.knowledge.repository;

import com.bo.knowledge.dto.SearchHit;
import com.bo.knowledge.ingestion.Chunk;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * STAGE 5 - INDEX, plus the two searches.
 * Plain JdbcTemplate because JPA does not know the pgvector "vector" type.
 * Every value is passed as a "?" parameter (parameterized SQL, no string concatenation of user input).
 */
@Repository
@RequiredArgsConstructor
public class ChunkRepository {

    private final JdbcTemplate jdbc;

    public void saveAll(Long documentId, List<Chunk> chunks, List<float[]> embeddings) {
        String sql = """
                INSERT INTO document_chunks (document_id, chunk_index, page_number, section, content, embedding)
                VALUES (?, ?, ?, ?, ?, ?::vector)
                """;
        for (int i = 0; i < chunks.size(); i++) {
            Chunk c = chunks.get(i);
            jdbc.update(sql, documentId, c.index(), c.pageNumber(), c.section(), c.content(),
                    toVectorLiteral(embeddings.get(i)));
        }
    }

    /** Semantic search: closest vectors first. score = cosine similarity (1 = same meaning). */
    public List<SearchHit> semanticSearch(float[] queryEmbedding, int limit) {
        String sql = """
                SELECT c.id, c.document_id, d.title, d.file_name, c.section, c.page_number, c.content,
                       1 - (c.embedding <=> ?::vector) AS score
                FROM document_chunks c JOIN documents d ON d.id = c.document_id
                ORDER BY c.embedding <=> ?::vector
                LIMIT ?
                """;
        String vector = toVectorLiteral(queryEmbedding);
        return jdbc.query(sql, HIT_MAPPER, vector, vector, limit);
    }

    /** Keyword search: Postgres full-text search, best ts_rank first. */
    public List<SearchHit> keywordSearch(String query, int limit) {
        String sql = """
                SELECT c.id, c.document_id, d.title, d.file_name, c.section, c.page_number, c.content,
                       ts_rank(c.content_tsv, websearch_to_tsquery('english', ?)) AS score
                FROM document_chunks c JOIN documents d ON d.id = c.document_id
                WHERE c.content_tsv @@ websearch_to_tsquery('english', ?)
                ORDER BY score DESC
                LIMIT ?
                """;
        return jdbc.query(sql, HIT_MAPPER, query, query, limit);
    }

    private static final RowMapper<SearchHit> HIT_MAPPER = (rs, row) -> new SearchHit(
            rs.getLong("id"),
            rs.getLong("document_id"),
            rs.getString("title"),
            rs.getString("file_name"),
            rs.getString("section"),
            (Integer) rs.getObject("page_number"),
            rs.getString("content"),
            rs.getDouble("score"),
            0.0);

    /** pgvector accepts a vector written as text: [0.1,0.2,0.3] */
    private static String toVectorLiteral(float[] vector) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(vector[i]);
        }
        return sb.append(']').toString();
    }
}
