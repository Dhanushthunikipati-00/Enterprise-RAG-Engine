package com.dhanush.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class QueryDecompositionService {

    private static final int MAX_QUESTIONS = 5;

    private static final Pattern NUMBERED_QUESTION =
            Pattern.compile(
                    "(?im)(?:^|\\s+)\\d{1,2}[.)]\\s+"
                            + "(?=(?:what|how|when|where|who|why|which|"
                            + "can|does|do|is|are|should|must)\\b)"
            );

    private static final Pattern COMBINED_QUESTION =
            Pattern.compile(
                    "(?i)(?:^|\\s+)(?:and|also|as well as)\\s+"
                            + "(?=(?:what|how|when|where|who|why|which|"
                            + "can|does|do|is|are|should|must)\\b)"
            );

    public List<String> decompose(String question) {

        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException(
                    "Question cannot be empty");
        }

        String input = question.trim();

        List<String> questions = new ArrayList<>();

        String[] numberedParts =
                NUMBERED_QUESTION.split(input);

        String first = numberedParts[0].strip();
        if (numberedParts.length > 2 || (numberedParts.length == 2
                && (first.isEmpty() || first.endsWith("?") || first.endsWith(":")))) {
            // The text before the first number can itself be a question.
            if (first.endsWith("?")) {
                splitQuestion(first, questions);
            }

            for (int i = 1; i < numberedParts.length; i++) {
                splitQuestion(numberedParts[i], questions);
            }

        } else {
            splitQuestion(input, questions);
        }

        if (questions.isEmpty()) {
            return List.of(input);
        }

        if (questions.size() > MAX_QUESTIONS) {
            return List.of(input);
        }

        return questions.stream()
                .distinct()
                .toList();
    }

    private void splitQuestion(
            String input,
            List<String> questions) {

        String[] sentences = input.split(
                "(?<=\\?)\\s+"
        );

        for (String sentence : sentences) {

            String[] parts =
                    COMBINED_QUESTION.split(sentence);

            for (String part : parts) {

                String cleaned = part.trim()
                        .replaceFirst("[,;]+$", "")
                        .trim();

                if (!cleaned.isBlank()) {

                    if (!cleaned.endsWith("?")) {
                        cleaned = cleaned + "?";
                    }

                    questions.add(cleaned);
                }
            }
        }
    }
}
