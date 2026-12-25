package com.dhanush.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VectorStorageServiceTest {

    @Mock
    private VectorStore vectorStore;

    @InjectMocks
    private VectorStorageService vectorStorageService;

    @Captor
    private ArgumentCaptor<List<Document>> documentCaptor;

    // Test 1 - Successfully store document chunks

    @Test
    void shouldStoreDocumentChunksSuccessfully() {

        UUID documentId = UUID.randomUUID();

        List<String> chunks = List.of(
                "First document chunk",
                "Second document chunk",
                "Third document chunk"
        );

        String result = vectorStorageService.storeChunks(
                "sample.txt",
                chunks,
                "1",
                documentId
        );

        assertEquals(documentId.toString(), result);

        verify(vectorStore).add(documentCaptor.capture());

        List<Document> documents = documentCaptor.getValue();

        assertEquals(3, documents.size());

        assertEquals(
                "First document chunk",
                documents.get(0).getText()
        );
    }

    // Test 2 - Verify owner ID metadata

    @Test
    void shouldStoreCorrectOwnerId() {

        UUID documentId = UUID.randomUUID();

        vectorStorageService.storeChunks(
                "sample.txt",
                List.of("Sample content"),
                "5",
                documentId
        );

        verify(vectorStore).add(documentCaptor.capture());

        Document document = documentCaptor.getValue().get(0);

        assertEquals(
                "5",
                document.getMetadata().get("ownerId")
        );
    }

    // Test 3 - Verify document ID metadata

    @Test
    void shouldStoreCorrectDocumentId() {

        UUID documentId = UUID.randomUUID();

        vectorStorageService.storeChunks(
                "sample.txt",
                List.of("Sample content"),
                "1",
                documentId
        );

        verify(vectorStore).add(documentCaptor.capture());

        Document document = documentCaptor.getValue().get(0);

        assertEquals(
                documentId.toString(),
                document.getMetadata().get("documentId")
        );
    }

    // Test 4 - Verify filename metadata

    @Test
    void shouldStoreCorrectFileName() {

        vectorStorageService.storeChunks(
                "company-handbook.pdf",
                List.of("Company policies"),
                "1",
                UUID.randomUUID()
        );

        verify(vectorStore).add(documentCaptor.capture());

        Document document = documentCaptor.getValue().get(0);

        assertEquals(
                "company-handbook.pdf",
                document.getMetadata().get("fileName")
        );
    }

    // Test 5 - Verify chunk numbering

    @Test
    void shouldMaintainCorrectChunkNumbering() {

        List<String> chunks = List.of(
                "First chunk",
                "Second chunk",
                "Third chunk"
        );

        vectorStorageService.storeChunks(
                "sample.txt",
                chunks,
                "1",
                UUID.randomUUID()
        );

        verify(vectorStore).add(documentCaptor.capture());

        List<Document> documents = documentCaptor.getValue();

        assertEquals(3, documents.size());

        for (int i = 0; i < documents.size(); i++) {

            assertEquals(
                    i + 1,
                    documents.get(i).getMetadata().get("chunkIndex")
            );

            assertEquals(
                    3,
                    documents.get(i).getMetadata().get("totalChunks")
            );
        }
    }

    // Test 6 - Reject missing owner ID

    @Test
    void shouldRejectMissingOwnerId() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> vectorStorageService.storeChunks(
                                "sample.txt",
                                List.of("Sample content"),
                                null,
                                UUID.randomUUID()
                        )
                );

        assertEquals(
                "Document owner is required",
                exception.getMessage()
        );

        verifyNoInteractions(vectorStore);
    }

    // Test 7 - Reject missing document ID

    @Test
    void shouldRejectMissingDocumentId() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> vectorStorageService.storeChunks(
                                "sample.txt",
                                List.of("Sample content"),
                                "1",
                                null
                        )
                );

        assertEquals(
                "Document ID is required",
                exception.getMessage()
        );

        verifyNoInteractions(vectorStore);
    }

    // Test 8 - Reject empty chunks

    @Test
    void shouldRejectEmptyChunks() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> vectorStorageService.storeChunks(
                                "sample.txt",
                                List.of(),
                                "1",
                                UUID.randomUUID()
                        )
                );

        assertEquals(
                "Document chunks cannot be empty",
                exception.getMessage()
        );

        verifyNoInteractions(vectorStore);
    }

    // Test 9 - Reject empty filename

    @Test
    void shouldRejectEmptyFileName() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> vectorStorageService.storeChunks(
                                "",
                                List.of("Sample content"),
                                "1",
                                UUID.randomUUID()
                        )
                );

        assertEquals(
                "File name cannot be empty",
                exception.getMessage()
        );

        verifyNoInteractions(vectorStore);
    }
}