package com.dhanush.service;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class TextChunkingServiceTest {

    private final TextChunkingService textChunkingService =
            new TextChunkingService();

    // Test 1 - Null input

    @Test
    void shouldReturnEmptyListForNullInput() {

        List<String> chunks =
                textChunkingService.chunkText(null);

        assertTrue(chunks.isEmpty());
    }

    // Test 2 - Empty input

    @Test
    void shouldReturnEmptyListForEmptyInput() {

        List<String> chunks =
                textChunkingService.chunkText("");

        assertTrue(chunks.isEmpty());
    }

    // Test 3 - Whitespace input

    @Test
    void shouldReturnEmptyListForBlankInput() {

        List<String> chunks =
                textChunkingService.chunkText("   \n\t  ");

        assertTrue(chunks.isEmpty());
    }

    // Test 4 - Short paragraph

    @Test
    void shouldCreateSingleChunkForShortText() {

        String text =
                "Java is an object oriented programming language.";

        List<String> chunks =
                textChunkingService.chunkText(text);

        assertEquals(1, chunks.size());

        assertEquals(text, chunks.get(0));
    }

    // Test 5 - Numbered sections

    @Test
    void shouldSeparateNumberedSections() {

        String text = """
                1. Java is a programming language.
                2. Spring Boot simplifies development.
                3. PostgreSQL is a relational database.
                """;

        List<String> chunks =
                textChunkingService.chunkText(text);

        assertEquals(3, chunks.size());

        assertTrue(chunks.get(0).contains("Java"));

        assertTrue(chunks.get(1).contains("Spring Boot"));

        assertTrue(chunks.get(2).contains("PostgreSQL"));
    }

    // Test 6 - Preserve document title

    @Test
    void shouldPreserveDocumentTitle() {

        String text = """
                COMPANY POLICIES
                1. Annual leave is 24 days.
                2. Sick leave is 12 days.
                """;

        List<String> chunks =
                textChunkingService.chunkText(text);

        assertEquals(2, chunks.size());

        assertTrue(chunks.get(0)
                .contains("COMPANY POLICIES"));

        assertTrue(chunks.get(1)
                .contains("COMPANY POLICIES"));
    }

    // Test 7 - Large document

    @Test
    void shouldSplitLargeDocument() {

        String text = IntStream.rangeClosed(1, 500)
                .mapToObj(i -> "word" + i)
                .collect(Collectors.joining(" "));

        List<String> chunks =
                textChunkingService.chunkText(text);

        assertEquals(3, chunks.size());

        for (String chunk : chunks) {

            assertTrue(
                    chunk.split("\\s+").length <= 200
            );
        }
    }

    // Test 8 - Verify 40-word overlap

    @Test
    void shouldMaintainChunkOverlap() {

        String text = IntStream.rangeClosed(1, 300)
                .mapToObj(i -> "word" + i)
                .collect(Collectors.joining(" "));

        List<String> chunks =
                textChunkingService.chunkText(text);

        assertEquals(2, chunks.size());

        String[] firstChunk =
                chunks.get(0).split("\\s+");

        String[] secondChunk =
                chunks.get(1).split("\\s+");

        for (int i = 0; i < 40; i++) {

            assertEquals(
                    firstChunk[160 + i],
                    secondChunk[i]
            );
        }
    }

    // Test 9 - Windows line endings

    @Test
    void shouldHandleWindowsLineEndings() {

        String text =
                "1. First section.\r\n" +
                        "2. Second section.\r\n" +
                        "3. Third section.";

        List<String> chunks =
                textChunkingService.chunkText(text);

        assertEquals(3, chunks.size());
    }

    // Test 10 - Exact chunk size boundary

    @Test
    void shouldHandleExactly200Words() {

        String text = IntStream.rangeClosed(1, 200)
                .mapToObj(i -> "word" + i)
                .collect(Collectors.joining(" "));

        List<String> chunks =
                textChunkingService.chunkText(text);

        assertEquals(1, chunks.size());

        assertEquals(
                200,
                chunks.get(0).split("\\s+").length
        );
    }
}