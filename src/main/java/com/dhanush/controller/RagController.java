
package com.dhanush.controller;

import com.dhanush.service.RagService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/rag")
public class RagController {

    private final RagService ragService;

    public RagController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping("/ask")
    public ResponseEntity<?> askQuestion(
            @RequestBody Map<String, String> request,
            @AuthenticationPrincipal Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null
                || jwt.getSubject().isBlank()) {

            return ResponseEntity.status(401)
                    .body(Map.of(
                            "error", "Authentication required"));
        }

        try {

            String question = request.get("question");
            String ownerId = jwt.getSubject();

            Map<String, Object> response =
                    ragService.askQuestion(
                            question, ownerId);

            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
