package com.dhanush.service;

import com.dhanush.repository.UploadedDocumentRepository;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SemanticSearchService {

    private final VectorStore vectorStore;

    private final UploadedDocumentRepository uploadedDocumentRepository;

    private static final int TOP_K = 8;

    private static final int MAX_RESULTS = 5;

    private static final int MAX_RAG_RESULTS = 3;

    private static final double SIMILARITY_THRESHOLD = 0.45;

    private static final double HIGH_SIMILARITY = 0.70;

    private static final Set<String> STOP_WORDS = Set.of(
            "what", "when", "where", "who", "why",
            "which", "how", "many", "much", "often",
            "frequently", "does", "do", "did", "is",
            "are", "was", "were", "the", "a", "an",
            "and", "or", "of", "in", "on", "at",
            "to", "for", "from", "with", "by",
            "about", "can", "could", "should",
            "would", "must", "will", "has", "have",
            "had", "be", "been", "being", "their",
            "our", "your", "my", "its", "this",
            "that", "these", "those", "please",
            "tell", "give", "explain", "available",
            "company", "employees", "employee",
            "annual", "annually", "per", "every",
            "s"
    );

    public SemanticSearchService(
            VectorStore vectorStore,
            UploadedDocumentRepository uploadedDocumentRepository) {

        this.vectorStore = vectorStore;
        this.uploadedDocumentRepository = uploadedDocumentRepository;
    }

    // Semantic Search
    public List<Document> search(
            String query,
            String ownerId) {

        List<Document> documents =
                retrieveDocuments(query, ownerId);

        Set<String> keywords = extractKeywords(query);

        return documents.stream()
                .sorted(Comparator
                        .comparingDouble(
                                (Document document) ->
                                        calculateRelevance(
                                                document, keywords))
                        .reversed())
                .limit(MAX_RESULTS)
                .toList();
    }

    // AI Assistant retrieval
    public List<Document> searchForAnswer(
            String query,
            String ownerId) {

        List<Document> documents =
                retrieveDocuments(query, ownerId);

        Set<String> keywords = extractKeywords(query);

        return documents.stream()
                .filter(document ->
                        isRelevant(document, keywords))
                .sorted(Comparator
                        .comparingDouble(
                                (Document document) ->
                                        calculateRelevance(
                                                document, keywords))
                        .reversed())
                .limit(MAX_RAG_RESULTS)
                .toList();
    }

    // Retrieve only registered documents owned by the user
    private List<Document> retrieveDocuments(
            String query,
            String ownerId) {

        // Validate search query
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(
                    "Search query cannot be empty");
        }

        // Validate document owner
        if (ownerId == null || ownerId.isBlank()) {
            throw new IllegalArgumentException(
                    "Document owner is required");
        }

        Long userId;

        try {
            userId = Long.valueOf(ownerId);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "Invalid document owner", e);
        }

        // Fetch registered documents belonging to this user
        Set<String> allowedDocumentIds =
                uploadedDocumentRepository
                        .findAllByOwnerIdOrderByUploadedAtDesc(userId)
                        .stream()
                        .filter(document ->
                                document.getDocumentId() != null)
                        .map(document ->
                                document.getDocumentId().toString())
                        .collect(Collectors.toSet());

        // Prevent retrieval when the user has no documents
        if (allowedDocumentIds.isEmpty()) {
            return List.of();
        }

        FilterExpressionBuilder filterBuilder =
                new FilterExpressionBuilder();

        // Apply ownership and document registration filters
        SearchRequest searchRequest =
                SearchRequest.builder()
                        .query(query.trim())
                        .topK(TOP_K)
                        .similarityThreshold(
                                SIMILARITY_THRESHOLD)
                        .filterExpression(
                                filterBuilder.and(
                                        filterBuilder.eq(
                                                "ownerId",
                                                ownerId),
                                        filterBuilder.in(
                                                "documentId",
                                                allowedDocumentIds.toArray())
                                ).build()
                        )
                        .build();

        // Perform vector similarity search
        List<Document> documents =
                vectorStore.similaritySearch(searchRequest);

        if (documents == null || documents.isEmpty()) {
            return List.of();
        }

        // Verify ownership and registration again
        // before returning retrieved documents
        return documents.stream()
                .filter(document ->
                        ownerId.equals(
                                document.getMetadata()
                                        .get("ownerId")))
                .filter(document ->
                        document.getMetadata()
                                .get("documentId")
                                instanceof String documentId
                                && allowedDocumentIds.contains(documentId))
                .toList();
    }

    // Extract meaningful keywords
    private Set<String> extractKeywords(String text) {

        if (text == null || text.isBlank()) {
            return Set.of();
        }

        return Arrays.stream(
                        text.toLowerCase(Locale.ROOT)
                                .split("[^\\p{L}\\p{N}]+"))
                .filter(word -> !word.isBlank())
                .filter(word -> !STOP_WORDS.contains(word))
                .map(this::normalizeWord)
                .collect(Collectors.toSet());
    }

    // Normalize plural words
    private String normalizeWord(String word) {

        if (word.length() > 4
                && word.endsWith("ies")) {

            return word.substring(
                    0, word.length() - 3) + "y";
        }

        if (word.length() > 4
                && word.endsWith("s")
                && !word.endsWith("ss")
                && !word.endsWith("us")
                && !word.endsWith("is")) {

            return word.substring(
                    0, word.length() - 1);
        }

        return word;
    }

    // Calculate keyword matching score
    private double calculateKeywordScore(
            Document document,
            Set<String> keywords) {

        if (keywords.isEmpty()) {
            return 0.0;
        }

        Set<String> documentWords =
                extractKeywords(document.getText());

        long matchingWords = keywords.stream()
                .filter(documentWords::contains)
                .count();

        return (double) matchingWords / keywords.size();
    }

    // Retrieve semantic similarity score
    private double getSimilarity(Document document) {

        Double score = document.getScore();

        return score == null ? 0.0 : score;
    }

    // Hybrid relevance ranking
    private double calculateRelevance(
            Document document,
            Set<String> keywords) {

        double semanticScore =
                getSimilarity(document);

        double keywordScore =
                calculateKeywordScore(document, keywords);

        return (semanticScore * 0.70)
                + (keywordScore * 0.30);
    }

    // Validate relevance for AI-generated answers
    private boolean isRelevant(
            Document document,
            Set<String> keywords) {

        double semanticScore =
                getSimilarity(document);

        double keywordScore =
                calculateKeywordScore(document, keywords);

        if (keywords.isEmpty()) {
            return semanticScore >= HIGH_SIMILARITY;
        }

        if (semanticScore >= HIGH_SIMILARITY) {
            return true;
        }

        return keywordScore >= 0.50;
    }
}