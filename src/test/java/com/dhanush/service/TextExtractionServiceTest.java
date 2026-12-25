package com.dhanush.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import org.apache.poi.xwpf.usermodel.XWPFDocument;

import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class TextExtractionServiceTest {

    private final TextExtractionService textExtractionService =
            new TextExtractionService();

    // ==========================================
    // Test 1 - Extract text from TXT file
    // ==========================================

    @Test
    void shouldExtractTextFromTxtFile() throws Exception {

        String content =
                "Java is a programming language.";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample.txt",
                "text/plain",
                content.getBytes(StandardCharsets.UTF_8)
        );

        String result =
                textExtractionService.extractText(file);

        assertEquals(content, result);
    }

    // ==========================================
    // Test 2 - Extract text from PDF file
    // ==========================================

    @Test
    void shouldExtractTextFromPdfFile() throws Exception {

        String content =
                "Enterprise RAG Engine PDF Testing";

        byte[] pdfBytes;

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output =
                     new ByteArrayOutputStream()) {

            PDPage page = new PDPage();

            document.addPage(page);

            try (PDPageContentStream stream =
                         new PDPageContentStream(
                                 document, page)) {

                stream.beginText();

                stream.setFont(
                        new PDType1Font(
                                Standard14Fonts.FontName.HELVETICA
                        ),
                        12
                );

                stream.newLineAtOffset(50, 700);

                stream.showText(content);

                stream.endText();
            }

            document.save(output);

            pdfBytes = output.toByteArray();
        }

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample.pdf",
                "application/pdf",
                pdfBytes
        );

        String result =
                textExtractionService.extractText(file);

        assertNotNull(result);

        assertTrue(result.contains(content));
    }

    // ==========================================
    // Test 3 - Extract text from DOCX file
    // ==========================================

    @Test
    void shouldExtractTextFromDocxFile() throws Exception {

        String content =
                "Enterprise RAG Engine DOCX Testing";

        byte[] docxBytes;

        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream output =
                     new ByteArrayOutputStream()) {

            document.createParagraph()
                    .createRun()
                    .setText(content);

            document.write(output);

            docxBytes = output.toByteArray();
        }

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample.docx",
                "application/vnd.openxmlformats-officedocument"
                        + ".wordprocessingml.document",
                docxBytes
        );

        String result =
                textExtractionService.extractText(file);

        assertNotNull(result);

        assertTrue(result.contains(content));
    }

    // ==========================================
    // Test 4 - Empty TXT file
    // ==========================================

    @Test
    void shouldReturnEmptyTextForEmptyTxtFile()
            throws Exception {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "empty.txt",
                "text/plain",
                new byte[0]
        );

        String result =
                textExtractionService.extractText(file);

        assertNotNull(result);

        assertTrue(result.isEmpty());
    }

    // ==========================================
    // Test 5 - Unsupported file format
    // ==========================================

    @Test
    void shouldRejectUnsupportedFileFormat() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample.csv",
                "text/csv",
                "Name,Age".getBytes(StandardCharsets.UTF_8)
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> textExtractionService
                                .extractText(file)
                );

        assertEquals(
                "Unsupported file format",
                exception.getMessage()
        );
    }

    // ==========================================
    // Test 6 - Corrupted PDF file
    // ==========================================

    @Test
    void shouldRejectCorruptedPdfFile() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "corrupted.pdf",
                "application/pdf",
                "Invalid PDF content"
                        .getBytes(StandardCharsets.UTF_8)
        );

        assertThrows(
                IOException.class,
                () -> textExtractionService.extractText(file)
        );
    }

    // ==========================================
    // Test 7 - Corrupted DOCX file
    // ==========================================

    @Test
    void shouldRejectCorruptedDocxFile() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "corrupted.docx",
                "application/vnd.openxmlformats-officedocument"
                        + ".wordprocessingml.document",
                "Invalid DOCX content"
                        .getBytes(StandardCharsets.UTF_8)
        );

        Exception exception = assertThrows(
                Exception.class,
                () -> textExtractionService.extractText(file)
        );

        assertTrue(
                exception instanceof IOException
                        || exception.getClass()
                        .getName()
                        .startsWith("org.apache.poi."),
                "Unexpected exception: "
                        + exception.getClass().getName()
        );
    }

    // ==========================================
    // Test 8 - Unicode and multilingual content
    // ==========================================

    @Test
    void shouldPreserveUnicodeCharacters()
            throws Exception {

        String content =
                "Hello World నమస్కారం ప్రపంచం नमस्ते दुनिया";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "unicode.txt",
                "text/plain",
                content.getBytes(StandardCharsets.UTF_8)
        );

        String result =
                textExtractionService.extractText(file);

        assertEquals(content, result);
    }

    // ==========================================
    // Test 9 - Uppercase file extension
    // ==========================================

    @Test
    void shouldSupportUppercaseFileExtension()
            throws Exception {

        String content =
                "Spring Boot Application";

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "DOCUMENT.TXT",
                "text/plain",
                content.getBytes(StandardCharsets.UTF_8)
        );

        String result =
                textExtractionService.extractText(file);

        assertEquals(content, result);
    }

    // ==========================================
    // Test 10 - Missing filename
    // ==========================================

    @Test
    void shouldRejectMissingFileName() {

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "",
                "text/plain",
                "Sample content"
                        .getBytes(StandardCharsets.UTF_8)
        );

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> textExtractionService
                                .extractText(file)
                );

        assertEquals(
                "Invalid file name",
                exception.getMessage()
        );
    }
}