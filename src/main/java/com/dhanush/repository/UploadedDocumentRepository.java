package com.dhanush.repository;

import com.dhanush.entity.UploadedDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UploadedDocumentRepository
        extends JpaRepository<UploadedDocument, Long> {

    boolean existsByOwnerIdAndFileHash(
            Long ownerId,
            String fileHash);

    Optional<UploadedDocument> findByOwnerIdAndFileHash(
            Long ownerId,
            String fileHash);

    Optional<UploadedDocument> findByDocumentIdAndOwnerId(
            UUID documentId,
            Long ownerId);

    List<UploadedDocument> findAllByOwnerIdOrderByUploadedAtDesc(
            Long ownerId);

    long countByOwnerId(Long ownerId);

    interface ProjectChunk {
        UUID getDocumentId();
        String getFileName();
        int getChunkIndex();
        String getContent();
    }

    // A short list question may have little vector similarity to the resume.
    // Include adjacent chunks for numbered entries, even without a repeated heading.
    @Query(value = """
            SELECT document_id AS "documentId", file_name AS "fileName",
                   chunk_index AS "chunkIndex", left(content, 8000) AS content
            FROM (
                SELECT d.document_id, d.file_name, d.uploaded_at, v.content,
                       CAST(v.metadata->>'chunkIndex' AS integer) AS chunk_index,
                       bool_or(v.content ILIKE '%projects%') OVER (
                           PARTITION BY d.document_id
                           ORDER BY CAST(v.metadata->>'chunkIndex' AS integer)
                           ROWS BETWEEN 5 PRECEDING AND CURRENT ROW
                       ) AS near_projects
                FROM uploaded_documents d
                JOIN vector_store v ON v.metadata->>'documentId' = CAST(d.document_id AS text)
                                   AND v.metadata->>'ownerId' = CAST(d.owner_id AS text)
                WHERE d.owner_id = :owner AND v.content IS NOT NULL
            ) passages
            WHERE near_projects
            ORDER BY uploaded_at DESC, document_id, chunk_index
            LIMIT 36
            """, nativeQuery = true)
    List<ProjectChunk> findProjectChunks(@Param("owner") Long ownerId);
}
