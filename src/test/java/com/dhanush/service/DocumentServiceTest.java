package com.dhanush.service;


import com.dhanush.entity.UploadedDocument;
import java.util.List;
import java.util.UUID;
import com.dhanush.repository.UploadedDocumentRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock
    private TextExtractionService textExtractionService;

    @Mock
    private TextChunkingService textChunkingService;

    @Mock
    private VectorStorageService vectorStorageService;

    @Mock
    private FileHashService fileHashService;

    @Mock
    private UploadedDocumentRepository uploadedDocumentRepository;

    @InjectMocks
    private DocumentService documentService;

    // Test 1 - Empty file

    @Test
    void shouldRejectEmptyFile() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "empty.txt",
                "text/plain",
                new byte[0]
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> documentService.uploadDocument(
                                file, "1")
                );

        assertEquals(
                "File cannot be empty",
                exception.getMessage()
        );

        verifyNoInteractions(vectorStorageService);
    }

    // Test 2 - Unsupported file format

    @Test
    void shouldRejectUnsupportedFile() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "data.csv",
                "text/csv",
                "Sample data".getBytes()
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> documentService.uploadDocument(
                                file, "1")
                );

        assertEquals(
                "Only PDF, DOCX and TXT files are supported",
                exception.getMessage()
        );

        verifyNoInteractions(vectorStorageService);
    }

    // Test 3 - Missing owner ID

    @Test
    void shouldRejectMissingOwnerId() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample.txt",
                "text/plain",
                "Sample content".getBytes()
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> documentService.uploadDocument(
                                file, null)
                );

        assertEquals(
                "Document owner is required",
                exception.getMessage()
        );

        verifyNoInteractions(uploadedDocumentRepository);
    }

    // Test 4 - Duplicate document

    @Test
    void shouldRejectDuplicateDocument() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample.txt",
                "text/plain",
                "Sample content".getBytes()
        );

        when(fileHashService.generateHash(file))
                .thenReturn("sampleHash");

        when(uploadedDocumentRepository
                .existsByOwnerIdAndFileHash(
                        1L, "sampleHash"))
                .thenReturn(true);

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> documentService.uploadDocument(
                                file, "1")
                );

        assertEquals(
                "This document has already been uploaded.",
                exception.getMessage()
        );

        verifyNoInteractions(
                textExtractionService,
                textChunkingService,
                vectorStorageService
        );
    }
    // Test 5 - Successful document upload

    @Test
    void shouldUploadDocumentSuccessfully() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample.txt",
                "text/plain",
                "Sample document content".getBytes()
        );

        when(fileHashService.generateHash(file))
                .thenReturn("sampleHash");

        when(uploadedDocumentRepository
                .existsByOwnerIdAndFileHash(1L, "sampleHash"))
                .thenReturn(false);

        when(textExtractionService.extractText(file))
                .thenReturn("Sample document content");

        List<String> chunks =
                List.of("Sample document content");

        when(textChunkingService.chunkText(
                "Sample document content"))
                .thenReturn(chunks);

        String result = documentService.uploadDocument(
                file, "1");

        assertTrue(result.contains(
                "Document stored successfully!"));

        assertTrue(result.contains("sample.txt"));

        verify(uploadedDocumentRepository)
                .saveAndFlush(any(UploadedDocument.class));

        verify(vectorStorageService).storeChunks(
                eq("sample.txt"),
                eq(chunks),
                eq("1"),
                any(UUID.class)
        );
    }

// Test 6 - Document without readable text

    @Test
    void shouldRejectUnreadableDocument() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "blank.txt",
                "text/plain",
                "   ".getBytes()
        );

        when(fileHashService.generateHash(file))
                .thenReturn("blankHash");

        when(textExtractionService.extractText(file))
                .thenReturn("   ");

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> documentService.uploadDocument(
                                file, "1")
                );

        assertEquals(
                "No readable text found in the document",
                exception.getMessage()
        );

        verifyNoInteractions(
                textChunkingService,
                vectorStorageService
        );
    }
}