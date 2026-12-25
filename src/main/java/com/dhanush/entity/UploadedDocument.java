package com.dhanush.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "uploaded_documents",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "unique_user_file_hash",
                        columnNames = {"owner_id", "file_hash"}
                )
        }
)
public class UploadedDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "document_id",
            nullable = false,
            unique = true)
    private UUID documentId;

    @Column(name = "file_name",
            nullable = false,
            length = 255)
    private String fileName;

    @Column(name = "file_hash",
            nullable = false,
            length = 64)
    private String fileHash;

    @Column(name = "owner_id",
            nullable = false)
    private Long ownerId;

    @Column(name = "total_chunks",
            nullable = false)
    private Integer totalChunks;

    @Column(name = "uploaded_at",
            nullable = false,
            updatable = false)
    private Instant uploadedAt = Instant.now();

    public UploadedDocument() {
    }

    public UploadedDocument(
            UUID documentId,
            String fileName,
            String fileHash,
            Long ownerId,
            Integer totalChunks) {

        this.documentId = documentId;
        this.fileName = fileName;
        this.fileHash = fileHash;
        this.ownerId = ownerId;
        this.totalChunks = totalChunks;
    }

    public Long getId() {
        return id;
    }

    public UUID getDocumentId() {
        return documentId;
    }

    public String getFileName() {
        return fileName;
    }

    public String getFileHash() {
        return fileHash;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public Integer getTotalChunks() {
        return totalChunks;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }
}