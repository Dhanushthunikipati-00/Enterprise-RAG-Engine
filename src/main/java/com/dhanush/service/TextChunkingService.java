package com.dhanush.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TextChunkingService {

    private static final int CHUNK_SIZE = 200;
    private static final int CHUNK_OVERLAP = 40;

    private static final Pattern SECTION_PATTERN =
            Pattern.compile(
                    "(?m)^[\\t ]*\\d{1,3}[.)][\\t ]+\\S"
            );

    public List<String> chunkText(String text) {

        List<String> chunks = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return chunks;
        }

        String normalizedText = text
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .strip();

        Matcher matcher =
                SECTION_PATTERN.matcher(normalizedText);

        List<Integer> sectionPositions =
                new ArrayList<>();

        while (matcher.find()) {
            sectionPositions.add(matcher.start());
        }

        // Use standard chunking for unstructured documents
        if (sectionPositions.size() < 2) {
            return splitByWordCount(normalizedText);
        }

        // Extract document title or introductory content
        String introduction = normalizedText
                .substring(0, sectionPositions.get(0))
                .strip();

        String documentTitle = "";

        if (!introduction.isBlank()) {

            if (introduction.split("\\s+").length <= 20) {
                documentTitle = introduction;
            } else {
                chunks.addAll(
                        splitByWordCount(introduction));
            }
        }

        // Process each numbered section independently
        for (int i = 0; i < sectionPositions.size(); i++) {

            int start = sectionPositions.get(i);

            int end;

            if (i + 1 < sectionPositions.size()) {
                end = sectionPositions.get(i + 1);
            } else {
                end = normalizedText.length();
            }

            String section = normalizedText
                    .substring(start, end)
                    .strip();

            if (!section.isBlank()) {

                if (!documentTitle.isBlank()) {
                    section = documentTitle
                            + "\n" + section;
                }

                chunks.addAll(splitByWordCount(section));
            }
        }

        return chunks;
    }

    private List<String> splitByWordCount(String text) {

        List<String> chunks = new ArrayList<>();

        if (text == null || text.isBlank()) {
            return chunks;
        }

        String[] words = text.strip().split("\\s+");

        int start = 0;

        while (start < words.length) {

            int end = Math.min(
                    start + CHUNK_SIZE,
                    words.length);

            String chunk = String.join(
                    " ",
                    Arrays.copyOfRange(words, start, end));

            chunks.add(chunk);

            if (end == words.length) {
                break;
            }

            start = end - CHUNK_OVERLAP;
        }

        return chunks;
    }
}