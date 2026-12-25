package com.dhanush.service;

import com.dhanush.dto.DocumentResponse;
import com.dhanush.entity.UploadedDocument;
import com.dhanush.repository.UploadedDocumentRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentManagementServiceTest {

    @Mock
    private UploadedDocumentRepository uploadedDocumentRepository;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private DocumentManagementService documentManagementService;

    // Test 1 - Retrieve user's documents

    @Test
    void shouldRetrieveUserDocuments() {

        UploadedDocument document =
                new UploadedDocument(
                        UUID.randomUUID(),
                        "sample.txt",
                        "sampleHash",
                        1L,
                        5
                );

        when(uploadedDocumentRepository
                .findAllByOwnerIdOrderByUploadedAtDesc(1L))
                .thenReturn(List.of(document));

        List<DocumentResponse> result =
                documentManagementService
                        .getUserDocuments("1");

        assertEquals(1, result.size());

        verify(uploadedDocumentRepository)
                .findAllByOwnerIdOrderByUploadedAtDesc(1L);
    }

    // Test 2 - User with no documents

    @Test
    void shouldReturnEmptyDocumentList() {

        when(uploadedDocumentRepository
                .findAllByOwnerIdOrderByUploadedAtDesc(2L))
                .thenReturn(List.of());

        List<DocumentResponse> result =
                documentManagementService
                        .getUserDocuments("2");

        assertTrue(result.isEmpty());
    }

    // Test 3 - Authorized document deletion

    @Test
    void shouldDeleteOwnedDocument() {

        UUID documentId = UUID.randomUUID();

        UploadedDocument document =
                new UploadedDocument(
                        documentId,
                        "sample.txt",
                        "sampleHash",
                        1L,
                        5
                );

        when(uploadedDocumentRepository
                .findByDocumentIdAndOwnerId(
                        documentId, 1L))
                .thenReturn(Optional.of(document));

        documentManagementService.deleteDocument(
                documentId, "1");

        verify(jdbcTemplate).update(
                anyString(),
                eq(documentId.toString()),
                eq("1")
        );

        verify(uploadedDocumentRepository)
                .delete(document);
    }

    // Test 4 - Unauthorized document deletion

    @Test
    void shouldPreventUnauthorizedDeletion() {

        UUID documentId = UUID.randomUUID();

        when(uploadedDocumentRepository
                .findByDocumentIdAndOwnerId(
                        documentId, 2L))
                .thenReturn(Optional.empty());

        NoSuchElementException exception =
                assertThrows(
                        NoSuchElementException.class,
                        () -> documentManagementService
                                .deleteDocument(documentId, "2")
                );

        assertEquals(
                "Document not found",
                exception.getMessage()
        );

        verify(uploadedDocumentRepository, never())
                .delete(any(UploadedDocument.class));

        verifyNoInteractions(jdbcTemplate);
    }

    // Test 5 - Missing document ID

    @Test
    void shouldRejectMissingDocumentId() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> documentManagementService
                                .deleteDocument(null, "1")
                );

        assertEquals(
                "Document ID is required",
                exception.getMessage()
        );

        verifyNoInteractions(
                uploadedDocumentRepository,
                jdbcTemplate
        );
    }

    // Test 6 - Invalid owner ID

    @Test
    void shouldRejectInvalidOwnerId() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> documentManagementService
                                .getUserDocuments("invalid")
                );

        assertEquals(
                "Invalid document owner ID",
                exception.getMessage()
        );

        verifyNoInteractions(uploadedDocumentRepository);
    }
}