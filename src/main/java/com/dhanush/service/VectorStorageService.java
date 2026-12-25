package com.dhanush.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class VectorStorageService {

    private final VectorStore vectorStore;

    public VectorStorageService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    // Require an existing document upload transaction
    @Transactional(propagation = Propagation.MANDATORY)
    public String storeChunks(
            String fileName,
            List<String> chunks,
            String ownerId,
            UUID documentId) {

        // Validate document owner
        if (ownerId == null || ownerId.isBlank()) {
            throw new IllegalArgumentException(
                    "Document owner is required");
        }

        // Validate document ID
        if (documentId == null) {
            throw new IllegalArgumentException(
                    "Document ID is required");
        }

        // Validate document chunks
        if (chunks == null || chunks.isEmpty()) {
            throw new IllegalArgumentException(
                    "Document chunks cannot be empty");
        }

        // Validate file name
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException(
                    "File name cannot be empty");
        }

        List<Document> documents =
                new ArrayList<>(chunks.size());

        for (int i = 0; i < chunks.size(); i++) {

            String chunk = chunks.get(i);

            if (chunk == null || chunk.isBlank()) {
                throw new IllegalArgumentException(
                        "Document contains an empty chunk");
            }

            Map<String, Object> metadata = Map.of(
                    "documentId", documentId.toString(),
                    "fileName", fileName,
                    "chunkIndex", i + 1,
                    "totalChunks", chunks.size(),
                    "ownerId", ownerId
            );

            Document document = new Document(
                    chunk,
                    metadata
            );

            documents.add(document);
        }

        // Allow storage failures to propagate
        // to the document upload transaction
        vectorStore.add(documents);

        return documentId.toString();
    }
}