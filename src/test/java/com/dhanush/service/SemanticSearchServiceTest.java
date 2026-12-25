package com.dhanush.service;

import com.dhanush.entity.UploadedDocument;
import com.dhanush.repository.UploadedDocumentRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SemanticSearchServiceTest {

    @Mock
    private VectorStore vectorStore;

    @Mock
    private UploadedDocumentRepository uploadedDocumentRepository;

    @InjectMocks
    private SemanticSearchService semanticSearchService;

    // Helper method to create registered documents

    private UploadedDocument createRegisteredDocument(
            UUID documentId,
            Long ownerId) {

        return new UploadedDocument(
                documentId,
                "sample.txt",
                "sampleHash",
                ownerId,
                1
        );
    }

    // Helper method to create vector documents

    private Document createVectorDocument(
            UUID documentId,
            String ownerId,
            String content) {

        return new Document(
                content,
                Map.of(
                        "documentId", documentId.toString(),
                        "ownerId", ownerId,
                        "fileName", "sample.txt",
                        "chunkIndex", 1,
                        "totalChunks", 1
                )
        );
    }

    // Test 1 - Retrieve authorized documents

    @Test
    void shouldRetrieveAuthorizedDocuments() {

        UUID documentId = UUID.randomUUID();

        UploadedDocument registered =
                createRegisteredDocument(documentId, 1L);

        Document vectorDocument =
                createVectorDocument(
                        documentId,
                        "1",
                        "Java is a programming language."
                );

        when(uploadedDocumentRepository
                .findAllByOwnerIdOrderByUploadedAtDesc(1L))
                .thenReturn(List.of(registered));

        when(vectorStore.similaritySearch(
                any(SearchRequest.class)))
                .thenReturn(List.of(vectorDocument));

        List<Document> results =
                semanticSearchService.search("Java", "1");

        assertEquals(1, results.size());

        assertEquals(
                "Java is a programming language.",
                results.get(0).getText()
        );
    }

    // Test 2 - Prevent another user's document access

    @Test
    void shouldPreventCrossUserDocumentAccess() {

        UUID documentId = UUID.randomUUID();

        UploadedDocument registered =
                createRegisteredDocument(documentId, 1L);

        Document unauthorizedDocument =
                createVectorDocument(
                        documentId,
                        "2",
                        "Private document belonging to user 2."
                );

        when(uploadedDocumentRepository
                .findAllByOwnerIdOrderByUploadedAtDesc(1L))
                .thenReturn(List.of(registered));

        when(vectorStore.similaritySearch(
                any(SearchRequest.class)))
                .thenReturn(List.of(unauthorizedDocument));

        List<Document> results =
                semanticSearchService.search(
                        "Private document", "1");

        assertTrue(results.isEmpty());
    }

    // Test 3 - Reject unregistered vector chunks

    @Test
    void shouldRejectUnregisteredDocumentChunks() {

        UUID registeredId = UUID.randomUUID();

        UUID unregisteredId = UUID.randomUUID();

        UploadedDocument registered =
                createRegisteredDocument(registeredId, 1L);

        Document unregisteredDocument =
                createVectorDocument(
                        unregisteredId,
                        "1",
                        "Unregistered document content."
                );

        when(uploadedDocumentRepository
                .findAllByOwnerIdOrderByUploadedAtDesc(1L))
                .thenReturn(List.of(registered));

        when(vectorStore.similaritySearch(
                any(SearchRequest.class)))
                .thenReturn(List.of(unregisteredDocument));

        List<Document> results =
                semanticSearchService.search(
                        "Document content", "1");

        assertTrue(results.isEmpty());
    }

    // Test 4 - User with no uploaded documents

    @Test
    void shouldReturnEmptyResultsForNewUser() {

        when(uploadedDocumentRepository
                .findAllByOwnerIdOrderByUploadedAtDesc(3L))
                .thenReturn(List.of());

        List<Document> results =
                semanticSearchService.search(
                        "Annual leave", "3");

        assertTrue(results.isEmpty());

        verifyNoInteractions(vectorStore);
    }

    // Test 5 - Reject empty search query

    @Test
    void shouldRejectEmptySearchQuery() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> semanticSearchService
                                .search("", "1")
                );

        assertEquals(
                "Search query cannot be empty",
                exception.getMessage()
        );

        verifyNoInteractions(
                uploadedDocumentRepository,
                vectorStore
        );
    }

    // Test 6 - Reject missing owner ID

    @Test
    void shouldRejectMissingOwnerId() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> semanticSearchService
                                .search("Java", null)
                );

        assertEquals(
                "Document owner is required",
                exception.getMessage()
        );

        verifyNoInteractions(
                uploadedDocumentRepository,
                vectorStore
        );
    }

    // Test 7 - Reject invalid owner ID

    @Test
    void shouldRejectInvalidOwnerId() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> semanticSearchService
                                .search("Java", "invalid")
                );

        assertEquals(
                "Invalid document owner",
                exception.getMessage()
        );

        verifyNoInteractions(
                uploadedDocumentRepository,
                vectorStore
        );
    }

    // Test 8 - Handle empty vector search results

    @Test
    void shouldHandleEmptyVectorSearchResults() {

        UUID documentId = UUID.randomUUID();

        UploadedDocument registered =
                createRegisteredDocument(documentId, 1L);

        when(uploadedDocumentRepository
                .findAllByOwnerIdOrderByUploadedAtDesc(1L))
                .thenReturn(List.of(registered));

        when(vectorStore.similaritySearch(
                any(SearchRequest.class)))
                .thenReturn(List.of());

        List<Document> results =
                semanticSearchService.search(
                        "Unknown topic", "1");

        assertTrue(results.isEmpty());
    }

    // Test 9 - Filter mixed ownership results

    @Test
    void shouldReturnOnlyOwnedDocumentsFromMixedResults() {

        UUID documentId = UUID.randomUUID();

        UploadedDocument registered =
                createRegisteredDocument(documentId, 1L);

        Document authorized =
                createVectorDocument(
                        documentId,
                        "1",
                        "Authorized document."
                );

        Document unauthorized =
                createVectorDocument(
                        UUID.randomUUID(),
                        "2",
                        "Unauthorized document."
                );

        when(uploadedDocumentRepository
                .findAllByOwnerIdOrderByUploadedAtDesc(1L))
                .thenReturn(List.of(registered));

        when(vectorStore.similaritySearch(
                any(SearchRequest.class)))
                .thenReturn(List.of(
                        unauthorized,
                        authorized
                ));

        List<Document> results =
                semanticSearchService.search(
                        "Document", "1");

        assertEquals(1, results.size());

        assertEquals(
                "1",
                results.get(0).getMetadata().get("ownerId")
        );

        assertEquals(
                "Authorized document.",
                results.get(0).getText()
        );
    }

    // Test 10 - Reject chunks without ownership metadata

    @Test
    void shouldRejectDocumentsWithoutOwnerMetadata() {

        UUID documentId = UUID.randomUUID();

        UploadedDocument registered =
                createRegisteredDocument(documentId, 1L);

        Document documentWithoutOwner =
                new Document(
                        "Document without owner.",
                        Map.of(
                                "documentId",
                                documentId.toString(),
                                "fileName",
                                "sample.txt"
                        )
                );

        when(uploadedDocumentRepository
                .findAllByOwnerIdOrderByUploadedAtDesc(1L))
                .thenReturn(List.of(registered));

        when(vectorStore.similaritySearch(
                any(SearchRequest.class)))
                .thenReturn(List.of(documentWithoutOwner));

        List<Document> results =
                semanticSearchService.search(
                        "Document", "1");

        assertTrue(results.isEmpty());
    }
}