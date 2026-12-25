
package com.dhanush.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class TextExtractionService {

    public String extractText(MultipartFile file)
            throws IOException {

        String fileName = file.getOriginalFilename();

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid file name");
        }

        String name = fileName.toLowerCase(Locale.ROOT);

        if (name.endsWith(".pdf")) {
            return extractPdf(file);
        }

        if (name.endsWith(".docx")) {
            return extractDocx(file);
        }

        if (name.endsWith(".txt")) {
            return extractTxt(file);
        }

        throw new IllegalArgumentException(
                "Unsupported file format");
    }

    private String extractPdf(MultipartFile file)
            throws IOException {

        try (PDDocument document =
                     Loader.loadPDF(file.getBytes())) {

            PDFTextStripper stripper =
                    new PDFTextStripper();

            return stripper.getText(document);
        }
    }

    private String extractDocx(MultipartFile file)
            throws IOException {

        try (XWPFDocument document =
                     new XWPFDocument(file.getInputStream());
             XWPFWordExtractor extractor =
                     new XWPFWordExtractor(document)) {

            return extractor.getText();
        }
    }

    private String extractTxt(MultipartFile file)
            throws IOException {

        return new String(
                file.getBytes(),
                StandardCharsets.UTF_8);
    }
}
