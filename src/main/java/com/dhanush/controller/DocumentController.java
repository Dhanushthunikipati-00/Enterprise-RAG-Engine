package com.dhanush.controller;

import com.dhanush.dto.DocumentResponse;
import com.dhanush.service.DocumentManagementService;
import com.dhanush.service.DocumentService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    private final DocumentManagementService
            documentManagementService;

    public DocumentController(
            DocumentService documentService,
            DocumentManagementService documentManagementService) {

        this.documentService = documentService;
        this.documentManagementService =
                documentManagementService;
    }

    // Upload document
    @PostMapping("/upload")
    public ResponseEntity<String> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt) {

        if (!isAuthenticated(jwt)) {
            return ResponseEntity.status(401)
                    .body("Authentication required");
        }

        try {

            String response =
                    documentService.uploadDocument(
                            file,
                            jwt.getSubject()
                    );

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(e.getMessage());
        }
    }

    // Retrieve uploaded documents
    @GetMapping
    public ResponseEntity<List<DocumentResponse>>
    getUserDocuments(
            @AuthenticationPrincipal Jwt jwt) {

        if (!isAuthenticated(jwt)) {
            return ResponseEntity.status(401).build();
        }

        List<DocumentResponse> documents =
                documentManagementService
                        .getUserDocuments(jwt.getSubject());

        return ResponseEntity.ok(documents);
    }

    // Delete document
    @DeleteMapping("/{documentId}")
    public ResponseEntity<String> deleteDocument(
            @PathVariable("documentId") UUID documentId,
            @AuthenticationPrincipal Jwt jwt) {

        if (!isAuthenticated(jwt)) {
            return ResponseEntity.status(401)
                    .body("Authentication required");
        }

        try {

            documentManagementService.deleteDocument(
                    documentId,
                    jwt.getSubject()
            );

            return ResponseEntity.ok(
                    "Document deleted successfully.");

        } catch (NoSuchElementException e) {

            return ResponseEntity.status(404)
                    .body("Document not found.");

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(e.getMessage());
        }
    }

    private boolean isAuthenticated(Jwt jwt) {

        return jwt != null
                && jwt.getSubject() != null
                && !jwt.getSubject().isBlank();
    }
}