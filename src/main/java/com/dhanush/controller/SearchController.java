
package com.dhanush.controller;

import com.dhanush.service.SemanticSearchService;

import org.springframework.ai.document.Document;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final SemanticSearchService semanticSearchService;

    public SearchController(
            SemanticSearchService semanticSearchService) {

        this.semanticSearchService = semanticSearchService;
    }

    @GetMapping
    public ResponseEntity<?> search(
            @RequestParam("query") String query,
            @AuthenticationPrincipal Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null
                || jwt.getSubject().isBlank()) {

            return ResponseEntity.status(401)
                    .body(Map.of(
                            "error", "Authentication required"));
        }

        try {

            String ownerId = jwt.getSubject();

            List<Document> documents =
                    semanticSearchService.search(
                            query, ownerId);

            List<Map<String, Object>> results =
                    documents.stream()
                            .map(document -> Map.<String, Object>of(
                                    "id", document.getId(),
                                    "content", document.getText(),
                                    "metadata", document.getMetadata(),
                                    "score", document.getScore() == null
                                            ? 0.0
                                            : document.getScore()
                            ))
                            .toList();

            return ResponseEntity.ok(results);

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
