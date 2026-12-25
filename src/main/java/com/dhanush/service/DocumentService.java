package com.dhanush.service;

import com.dhanush.entity.UploadedDocument;
import com.dhanush.repository.UploadedDocumentRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class DocumentService {

    private final TextExtractionService textExtractionService;
    private final TextChunkingService textChunkingService;
    private final VectorStorageService vectorStorageService;
    private final FileHashService fileHashService;

    private final UploadedDocumentRepository
            uploadedDocumentRepository;

    public DocumentService(
            TextExtractionService textExtractionService,
            TextChunkingService textChunkingService,
            VectorStorageService vectorStorageService,
            FileHashService fileHashService,
            UploadedDocumentRepository uploadedDocumentRepository) {

        this.textExtractionService = textExtractionService;
        this.textChunkingService = textChunkingService;
        this.vectorStorageService = vectorStorageService;
        this.fileHashService = fileHashService;
        this.uploadedDocumentRepository =
                uploadedDocumentRepository;
    }

    @Transactional
    public String uploadDocument(
            MultipartFile file,
            String ownerId) {

        // Validate document owner
        if (ownerId == null || ownerId.isBlank()) {
            throw new IllegalArgumentException(
                    "Document owner is required");
        }

        Long userId;

        try {
            userId = Long.parseLong(ownerId);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid document owner ID", e);
        }

        // Validate uploaded file
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException(
                    "File cannot be empty");
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid file name");
        }

        if (fileName.length() > 255) {
            throw new IllegalArgumentException(
                    "File name is too long");
        }

        // Validate file extension
        String lowerCaseFileName =
                fileName.toLowerCase(Locale.ROOT);

        if (!lowerCaseFileName.endsWith(".pdf")
                && !lowerCaseFileName.endsWith(".docx")
                && !lowerCaseFileName.endsWith(".txt")) {

            throw new IllegalArgumentException(
                    "Only PDF, DOCX and TXT files are supported");
        }

        try {

            // Generate SHA-256 fingerprint
            String fileHash =
                    fileHashService.generateHash(file);

            // Check for duplicate documents
            boolean duplicate =
                    uploadedDocumentRepository
                            .existsByOwnerIdAndFileHash(
                                    userId, fileHash);

            if (duplicate) {
                throw new IllegalArgumentException(
                        "This document has already been uploaded.");
            }

            // Extract document text
            String extractedText =
                    textExtractionService.extractText(file);

            if (extractedText == null
                    || extractedText.isBlank()) {

                throw new IllegalArgumentException(
                        "No readable text found in the document");
            }

            // Generate document chunks
            List<String> chunks =
                    textChunkingService.chunkText(extractedText);

            if (chunks.isEmpty()) {
                throw new IllegalArgumentException(
                        "Unable to generate document chunks");
            }

            // Generate a shared document ID
            UUID documentId = UUID.randomUUID();

            // Create document tracking record
            UploadedDocument uploadedDocument =
                    new UploadedDocument(
                            documentId,
                            fileName,
                            fileHash,
                            userId,
                            chunks.size()
                    );

            // Register document before generating embeddings
            try {

                uploadedDocumentRepository
                        .saveAndFlush(uploadedDocument);

            } catch (DataIntegrityViolationException e) {

                if (isDuplicateConstraint(e)) {

                    throw new IllegalArgumentException(
                            "This document has already been uploaded.",
                            e);
                }

                throw e;
            }

            // Store embeddings in pgvector
            vectorStorageService.storeChunks(
                    fileName,
                    chunks,
                    userId.toString(),
                    documentId
            );


            return "Document stored successfully!"
                    + "\nDocument ID: " + documentId
                    + "\nFile name: " + fileName
                    + "\nTotal chunks stored: " + chunks.size();

        } catch (IOException e) {

            throw new IllegalArgumentException(
                    "Failed to read or extract document text", e);
        }
    }

    private boolean isDuplicateConstraint(Throwable exception) {

        Throwable cause = exception;

        while (cause != null) {

            if (cause instanceof
                    org.hibernate.exception.ConstraintViolationException
                            violation) {

                if ("unique_user_file_hash".equalsIgnoreCase(
                        violation.getConstraintName())) {

                    return true;
                }
            }

            cause = cause.getCause();
        }

        return false;
    }
}