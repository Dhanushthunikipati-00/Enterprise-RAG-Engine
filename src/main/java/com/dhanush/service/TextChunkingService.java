package com.dhanush.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TextChunkingService {

    private static final int CHUNK_SIZE = 200;
    private static final int CHUNK_OVERLAP = 40;

    // Consecutive word windows overlap. Independent numbered sections do not.
    static String withoutOverlap(StringBuilder previous, String next) {
        Matcher words = Pattern.compile("\\S+").matcher(next);
        for (int i = 0; i < CHUNK_OVERLAP; i++) {
            if (!words.find()) return next;
        }
        int end = words.end();
        if (previous.length() >= end && previous.substring(previous.length() - end).equals(next.substring(0, end))) {
            return next.substring(end).stripLeading();
        }
        return next;
    }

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

        // Keep the original line breaks between headings, titles and descriptions.
        Matcher word = Pattern.compile("\\S+").matcher(text);
        List<Integer> starts = new ArrayList<>();
        while (word.find()) {
            starts.add(word.start());
        }

        int start = 0;

        while (start < starts.size()) {

            int end = Math.min(
                    start + CHUNK_SIZE,
                    starts.size());

            int stop = end == starts.size() ? text.length() : starts.get(end);
            chunks.add(text.substring(starts.get(start), stop).stripTrailing());

            if (end == starts.size()) {
                break;
            }

            start = end - CHUNK_OVERLAP;
        }

        return chunks;
    }
}
