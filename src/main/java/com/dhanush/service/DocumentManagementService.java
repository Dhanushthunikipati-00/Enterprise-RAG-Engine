package com.dhanush.service;

import com.dhanush.dto.DocumentResponse;
import com.dhanush.entity.UploadedDocument;
import com.dhanush.repository.UploadedDocumentRepository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class DocumentManagementService {

    private final UploadedDocumentRepository
            uploadedDocumentRepository;

    private final JdbcTemplate jdbcTemplate;

    public DocumentManagementService(
            UploadedDocumentRepository uploadedDocumentRepository,
            JdbcTemplate jdbcTemplate) {

        this.uploadedDocumentRepository =
                uploadedDocumentRepository;

        this.jdbcTemplate = jdbcTemplate;
    }

    // Retrieve documents belonging to the logged-in user
    @Transactional(readOnly = true)
    public List<DocumentResponse> getUserDocuments(
            String ownerId) {

        Long userId = validateOwnerId(ownerId);

        return uploadedDocumentRepository
                .findAllByOwnerIdOrderByUploadedAtDesc(userId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Delete document and associated vector embeddings
    @Transactional
    public void deleteDocument(
            UUID documentId,
            String ownerId) {

        Long userId = validateOwnerId(ownerId);

        if (documentId == null) {
            throw new IllegalArgumentException(
                    "Document ID is required");
        }

        UploadedDocument document =
                uploadedDocumentRepository
                        .findByDocumentIdAndOwnerId(
                                documentId, userId)
                        .orElseThrow(() ->
                                new java.util.NoSuchElementException(
                                        "Document not found"));

        String sql = """
                DELETE FROM vector_store
                WHERE metadata->>'documentId' = ?
                AND metadata->>'ownerId' = ?
                """;

        jdbcTemplate.update(
                sql,
                documentId.toString(),
                userId.toString()
        );

        uploadedDocumentRepository.delete(document);
    }

    // Validate authenticated owner ID
    private Long validateOwnerId(String ownerId) {

        if (ownerId == null || ownerId.isBlank()) {
            throw new IllegalArgumentException(
                    "Document owner is required");
        }

        try {
            return Long.parseLong(ownerId);

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid document owner ID", e);
        }
    }

    // Convert entity into response DTO
    private DocumentResponse convertToResponse(
            UploadedDocument document) {

        return new DocumentResponse(
                document.getDocumentId(),
                document.getFileName(),
                extractFileType(document.getFileName()),
                document.getTotalChunks(),
                document.getUploadedAt()
        );
    }

    // Extract file extension
    private String extractFileType(String fileName) {

        int lastDot = fileName.lastIndexOf('.');

        if (lastDot == -1
                || lastDot == fileName.length() - 1) {
            return "UNKNOWN";
        }

        return fileName.substring(lastDot + 1)
                .toUpperCase(Locale.ROOT);
    }
}