package com.dhanush.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class FileHashServiceTest {

    private final FileHashService fileHashService =
            new FileHashService();

    // Test 1 - Generate a valid file hash

    @Test
    void shouldGenerateValidHash() throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample.txt",
                "text/plain",
                "Hello World".getBytes(StandardCharsets.UTF_8)
        );

        String hash = fileHashService.generateHash(file);

        assertNotNull(hash);
        assertFalse(hash.isBlank());
        assertEquals(64, hash.length());
    }

    // Test 2 - Identical content generates identical hashes

    @Test
    void shouldGenerateSameHashForSameContent()
            throws Exception {

        MockMultipartFile file1 = new MockMultipartFile(
                "file",
                "sample.txt",
                "text/plain",
                "Java Programming".getBytes(StandardCharsets.UTF_8)
        );

        MockMultipartFile file2 = new MockMultipartFile(
                "file",
                "sample.txt",
                "text/plain",
                "Java Programming".getBytes(StandardCharsets.UTF_8)
        );

        String hash1 = fileHashService.generateHash(file1);

        String hash2 = fileHashService.generateHash(file2);

        assertEquals(hash1, hash2);
    }

    // Test 3 - Different filenames with identical content

    @Test
    void shouldDetectRenamedDuplicateFile()
            throws Exception {

        MockMultipartFile file1 = new MockMultipartFile(
                "file",
                "original.txt",
                "text/plain",
                "Spring Boot".getBytes(StandardCharsets.UTF_8)
        );

        MockMultipartFile file2 = new MockMultipartFile(
                "file",
                "renamed.txt",
                "text/plain",
                "Spring Boot".getBytes(StandardCharsets.UTF_8)
        );

        assertEquals(
                fileHashService.generateHash(file1),
                fileHashService.generateHash(file2)
        );
    }

    // Test 4 - Different content with identical filenames

    @Test
    void shouldGenerateDifferentHashesForDifferentContent()
            throws Exception {

        MockMultipartFile file1 = new MockMultipartFile(
                "file",
                "document.txt",
                "text/plain",
                "First document".getBytes(StandardCharsets.UTF_8)
        );

        MockMultipartFile file2 = new MockMultipartFile(
                "file",
                "document.txt",
                "text/plain",
                "Second document".getBytes(StandardCharsets.UTF_8)
        );

        assertNotEquals(
                fileHashService.generateHash(file1),
                fileHashService.generateHash(file2)
        );
    }

    // Test 5 - Verify hexadecimal hash format

    @Test
    void shouldGenerateHexadecimalHash()
            throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.txt",
                "text/plain",
                "Enterprise RAG Engine"
                        .getBytes(StandardCharsets.UTF_8)
        );

        String hash = fileHashService.generateHash(file);

        assertTrue(hash.matches("[a-fA-F0-9]{64}"));
    }

    // Test 6 - Repeated hashing consistency

    @Test
    void shouldGenerateConsistentHashOnRepeatedCalls()
            throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.txt",
                "text/plain",
                "Document testing"
                        .getBytes(StandardCharsets.UTF_8)
        );

        String firstHash =
                fileHashService.generateHash(file);

        String secondHash =
                fileHashService.generateHash(file);

        String thirdHash =
                fileHashService.generateHash(file);

        assertEquals(firstHash, secondHash);
        assertEquals(secondHash, thirdHash);
    }
}