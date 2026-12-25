package com.dhanush.dto;

import java.time.Instant;
import java.util.UUID;

public record DocumentResponse(
        UUID documentId,
        String fileName,
        String fileType,
        Integer totalChunks,
        Instant uploadedAt
) {
}