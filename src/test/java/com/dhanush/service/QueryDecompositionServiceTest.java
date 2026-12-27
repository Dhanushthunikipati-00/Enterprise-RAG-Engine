package com.dhanush.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class QueryDecompositionServiceTest {

    private final QueryDecompositionService service =
            new QueryDecompositionService();

    @Test
    void dropsConnectorAfterQuestionMarkWithoutChangingTopics() {
        assertEquals(List.of("What is the registration fee?", "who is the instructor?"),
                service.decompose("What is the registration fee? And who is the instructor?"));
    }

    @Test
    void keepsTheUnnumberedFirstQuestionInAMixedList() {
        assertEquals(List.of("Who is the instructor?", "What is the venue?", "How long is lunch?"),
                service.decompose("Who is the instructor? 2. What is the venue? 3) How long is lunch?"));
    }

    @Test
    void ignoresPreambleBeforeNumberedList() {
        assertEquals(List.of("Who is the instructor?", "What is the venue?"),
                service.decompose("Please answer:\n1. Who is the instructor?\n2. What is the venue?"));
    }

    // Test 1 - Single question

    @Test
    void shouldHandleSingleQuestion() {

        String question = "What is Java?";

        List<String> result = service.decompose(question);

        assertEquals(1, result.size());

        assertEquals("What is Java?", result.get(0));
    }

    // Test 2 - Multiple questions

    @Test
    void shouldSplitMultipleQuestions() {

        String question =
                "What is Java? What is Spring Boot?";

        List<String> result = service.decompose(question);

        assertEquals(2, result.size());

        assertEquals("What is Java?", result.get(0));

        assertEquals("What is Spring Boot?", result.get(1));
    }

    // Test 3 - Questions connected using AND

    @Test
    void shouldSplitQuestionsConnectedByAnd() {

        String question =
                "What is Java and what is Python?";

        List<String> result = service.decompose(question);

        assertEquals(2, result.size());

        assertEquals("What is Java?", result.get(0));

        assertEquals("what is Python?", result.get(1));
    }

    // Test 4 - Numbered questions

    @Test
    void shouldSplitNumberedQuestions() {

        String question = """
                1. What is Java?
                2. What is Spring Boot?
                3. What is PostgreSQL?
                """;

        List<String> result = service.decompose(question);

        assertEquals(3, result.size());

        assertEquals("What is Java?", result.get(0));

        assertEquals("What is Spring Boot?", result.get(1));

        assertEquals("What is PostgreSQL?", result.get(2));
    }

    // Test 5 - Remove duplicate questions

    @Test
    void shouldRemoveDuplicateQuestions() {

        String question =
                "What is Java? What is Java?";

        List<String> result = service.decompose(question);

        assertEquals(1, result.size());

        assertEquals("What is Java?", result.get(0));
    }

    // Test 6 - Automatically add question mark

    @Test
    void shouldAddMissingQuestionMark() {

        String question = "What is Java";

        List<String> result = service.decompose(question);

        assertEquals(1, result.size());

        assertEquals("What is Java?", result.get(0));
    }

    // Test 7 - Reject null input

    @Test
    void shouldRejectNullQuestion() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.decompose(null)
                );

        assertEquals(
                "Question cannot be empty",
                exception.getMessage()
        );
    }

    // Test 8 - Reject whitespace input

    @Test
    void shouldRejectBlankQuestion() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.decompose("   ")
                );

        assertEquals(
                "Question cannot be empty",
                exception.getMessage()
        );
    }

    // Test 9 - Handle more than five questions

    @Test
    void shouldHandleMaximumQuestionLimit() {

        String question =
                "What is Java? What is Python? " +
                        "What is SQL? What is Docker? " +
                        "What is React? What is Hibernate?";

        List<String> result = service.decompose(question);

        assertEquals(1, result.size());

        assertEquals(question, result.get(0));
    }

    // Test 10 - Preserve a single combined topic

    @Test
    void shouldNotSplitCombinedTopic() {

        String question =
                "What are the advantages and disadvantages of Java?";

        List<String> result = service.decompose(question);

        assertEquals(1, result.size());

        assertEquals(question, result.get(0));
    }
}
