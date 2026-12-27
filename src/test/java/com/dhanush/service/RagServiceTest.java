package com.dhanush.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RagServiceTest {

    @Mock
    private SemanticSearchService search;

    @Mock
    private QueryDecompositionService decomposition;

    @Mock
    private ChatClient.Builder builder;

    @Mock
    private ChatClient chat;

    @Mock
    private ChatClient.ChatClientRequestSpec requestSpec;

    @Mock
    private ChatClient.CallResponseSpec responseSpec;

    private RagService ragService;

    private static final String MISSING =
            "The information is not available in the uploaded documents.";

    @BeforeEach
    void setUp() {

        when(builder.build()).thenReturn(chat);

        ragService = new RagService(
                search,
                decomposition,
                builder, mock(ResumeProjectService.class)
        );
    }

    // Create a sample document

    private Document createDocument(String content) {

        return new Document(
                content,
                Map.of(
                        "fileName", "sample.txt",
                        "ownerId", "1",
                        "documentId", UUID.randomUUID().toString()
                )
        );
    }

    // Configure simulated AI responses

    private void mockAiResponses(
            String first,
            String... remaining) {

        when(chat.prompt()).thenReturn(requestSpec);

        when(requestSpec.system(anyString()))
                .thenReturn(requestSpec);

        when(requestSpec.user(anyString()))
                .thenReturn(requestSpec);

        when(requestSpec.call())
                .thenReturn(responseSpec);

        when(responseSpec.content())
                .thenReturn(first, remaining);
    }

    // Test 1 - Empty question

    @Test
    void shouldRejectEmptyQuestion() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ragService.askQuestion("", "1")
                );

        assertEquals(
                "Question cannot be empty",
                exception.getMessage()
        );

        verifyNoInteractions(search, decomposition, chat);
    }

    // Test 2 - Missing owner ID

    @Test
    void shouldRejectMissingOwnerId() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ragService.askQuestion(
                                "What is Java?", null)
                );

        assertEquals(
                "Document owner is required",
                exception.getMessage()
        );

        verifyNoInteractions(search, decomposition, chat);
    }

    // Test 3 - No documents available

    @Test
    void shouldReturnMissingWhenNoDocumentsExist() {

        String question = "What is Java?";

        when(decomposition.decompose(question))
                .thenReturn(List.of(question));

        when(search.search(question, "1"))
                .thenReturn(List.of());

        Map<String, Object> result =
                ragService.askQuestion(question, "1");

        assertEquals(MISSING, result.get("answer"));

        assertEquals(List.of(), result.get("sources"));

        verifyNoInteractions(chat);
    }

    @Test
    void extractsDecimalAmountsWithUnitsWithoutNeedingTheModel() {
        String question = "What is the registration fee?";
        when(decomposition.decompose(question)).thenReturn(List.of(question));
        when(search.search(question, "1")).thenReturn(List.of(
                createDocument("2. The registration fee is 450.50 rupees.")));
        var result = ragService.askQuestion(question, "1");

        assertEquals("450.50 rupees", result.get("answer"));
        assertEquals(List.of("sample.txt"), result.get("sources"));
        verifyNoInteractions(chat);
    }

    @Test
    void decimalExtractionDoesNotIncludeTheNextSentence() {
        String question = "What is the registration fee?";
        when(decomposition.decompose(question)).thenReturn(List.of(question));
        when(search.search(question, "1")).thenReturn(List.of(
                createDocument("The registration fee is 450.50 rupees. Lunch costs extra.")));
        mockAiResponses("450.50 rupees", "YES");

        var result = ragService.askQuestion(question, "1");

        assertEquals("450.50 rupees", result.get("answer"));
        verify(chat, times(2)).prompt();
    }

    // Test 4 - Direct factual answer extraction

    @Test
    void shouldExtractDirectFactualAnswer() {

        String question = "Who is the instructor?";

        Document document = createDocument(
                "3. The instructor is Mira Rao."
        );

        when(decomposition.decompose(question))
                .thenReturn(List.of(question));

        when(search.search(question, "1"))
                .thenReturn(List.of(document));

        Map<String, Object> result =
                ragService.askQuestion(question, "1");

        assertEquals("Mira Rao", result.get("answer"));

        assertEquals(
                List.of("sample.txt"),
                result.get("sources")
        );

        verifyNoInteractions(chat);
    }

    // Test 5 - Preserve numerical values and units

    @Test
    void shouldPreserveNumericalUnits() {

        String question = "What is the registration fee?";

        Document document = createDocument(
                "2. The registration fee is 450 rupees."
        );

        when(decomposition.decompose(question))
                .thenReturn(List.of(question));

        when(search.search(question, "1"))
                .thenReturn(List.of(document));

        Map<String, Object> result =
                ragService.askQuestion(question, "1");

        assertEquals(
                "450 rupees",
                result.get("answer")
        );

        verifyNoInteractions(chat);
    }

    // Test 6 - Duration extraction

    @Test
    void shouldExtractDurationCorrectly() {

        String question =
                "How long does the lunch break last?";

        Document document = createDocument(
                "5. The lunch break lasts 40 minutes."
        );

        when(decomposition.decompose(question))
                .thenReturn(List.of(question));

        when(search.search(question, "1"))
                .thenReturn(List.of(document));

        Map<String, Object> result =
                ragService.askQuestion(question, "1");

        assertEquals(
                "40 minutes",
                result.get("answer")
        );

        verifyNoInteractions(chat);
    }

    // Test 7 - Multiple retrieved document chunks

    @Test
    void shouldFindAnswerFromMultipleChunks() {

        String question = "Who is the instructor?";

        Document first = createDocument(
                "The workshop venue is Cedar Hall."
        );

        Document second = createDocument(
                "The instructor is Mira Rao."
        );

        Document third = createDocument(
                "The coding session uses Java."
        );

        when(decomposition.decompose(question))
                .thenReturn(List.of(question));

        when(search.search(question, "1"))
                .thenReturn(List.of(first, second, third));

        Map<String, Object> result =
                ragService.askQuestion(question, "1");

        assertEquals(
                "Mira Rao",
                result.get("answer")
        );

        verifyNoInteractions(chat);
    }

    // Test 8 - Reject conflicting direct answers

    @Test
    void shouldRejectConflictingAnswers() {

        String question = "Who is the instructor?";

        Document first = createDocument(
                "The instructor is Mira Rao."
        );

        Document second = createDocument(
                "The instructor is Rahul Sharma."
        );

        when(decomposition.decompose(question))
                .thenReturn(List.of(question));

        when(search.search(question, "1"))
                .thenReturn(List.of(first, second));

        Map<String, Object> result =
                ragService.askQuestion(question, "1");

        assertEquals(MISSING, result.get("answer"));

        assertEquals(List.of(), result.get("sources"));

        verifyNoInteractions(chat);
    }

    // Test 9 - Accept a verified AI answer

    @Test
    void shouldAcceptVerifiedAiAnswer() {

        String question =
                "Which programming language does the coding session use?";

        Document document = createDocument(
                "The coding session uses Java."
        );

        when(decomposition.decompose(question))
                .thenReturn(List.of(question));

        when(search.search(question, "1"))
                .thenReturn(List.of(document));

        mockAiResponses("Java", "YES");

        Map<String, Object> result =
                ragService.askQuestion(question, "1");

        assertEquals("Java", result.get("answer"));

        assertEquals(
                List.of("sample.txt"),
                result.get("sources")
        );

        verify(chat, times(2)).prompt();
    }

    // Test 10 - Reject unsupported AI-generated content

    @Test
    void shouldRejectHallucinatedAnswer() {

        String question =
                "Which programming language does the coding session use?";

        Document document = createDocument(
                "The coding session uses Java."
        );

        when(decomposition.decompose(question))
                .thenReturn(List.of(question));

        when(search.search(question, "1"))
                .thenReturn(List.of(document));

        mockAiResponses("Python");

        Map<String, Object> result =
                ragService.askQuestion(question, "1");

        assertEquals(MISSING, result.get("answer"));

        assertEquals(List.of(), result.get("sources"));
    }

    // Test 11 - Reject answers denied by AI verification

    @Test
    void shouldRejectUnverifiedAiAnswer() {

        String question =
                "What is the workshop date?";

        Document document = createDocument(
                "The workshop venue is Cedar Hall."
        );

        when(decomposition.decompose(question))
                .thenReturn(List.of(question));

        when(search.search(question, "1"))
                .thenReturn(List.of(document));

        mockAiResponses("Cedar Hall", "NO");

        Map<String, Object> result =
                ragService.askQuestion(question, "1");

        assertEquals(MISSING, result.get("answer"));

        assertEquals(List.of(), result.get("sources"));
    }

    // Test 12 - Handle NONE response from AI

    @Test
    void shouldHandleMissingAiResponse() {

        String question =
                "What is the instructor's salary?";

        Document document = createDocument(
                "The instructor is Mira Rao."
        );

        when(decomposition.decompose(question))
                .thenReturn(List.of(question));

        when(search.search(question, "1"))
                .thenReturn(List.of(document));

        mockAiResponses("NONE");

        Map<String, Object> result =
                ragService.askQuestion(question, "1");

        assertEquals(MISSING, result.get("answer"));

        assertEquals(List.of(), result.get("sources"));
    }
}
