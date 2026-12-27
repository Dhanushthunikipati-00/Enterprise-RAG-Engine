package com.dhanush.service;

import com.dhanush.repository.UploadedDocumentRepository;
import com.dhanush.repository.UploadedDocumentRepository.ProjectChunk;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.chat.client.ChatClient;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ResumeProjectServiceTest {
    private final UploadedDocumentRepository repository = mock(UploadedDocumentRepository.class);
    private final ChatClient chat = mock(ChatClient.class);
    private final Set<String> sources = new LinkedHashSet<>();
    private ResumeProjectService service;
    private static final String QUESTION = "Which projects have they completed?";

    @BeforeEach
    void setup() {
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        when(builder.build()).thenReturn(chat);
        service = new ResumeProjectService(repository, builder);
    }

    private ProjectChunk chunk(String name, int index, String content) {
        ProjectChunk chunk = mock(ProjectChunk.class);
        when(chunk.getDocumentId()).thenReturn(UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        when(chunk.getFileName()).thenReturn(name);
        when(chunk.getChunkIndex()).thenReturn(index);
        when(chunk.getContent()).thenReturn(content);
        return chunk;
    }

    private void modelReturns(String titles) {
        var spec = mock(ChatClient.ChatClientRequestSpec.class);
        var response = mock(ChatClient.CallResponseSpec.class);
        when(chat.prompt()).thenReturn(spec);
        when(spec.system(anyString())).thenReturn(spec);
        when(spec.user(anyString())).thenReturn(spec);
        when(spec.call()).thenReturn(response);
        when(response.content()).thenReturn(titles);
    }

    @ParameterizedTest
    @ValueSource(strings = {QUESTION, "What projects did the candidate complete?",
            "List the projects on this resume", "What are their projects?", "Show me all projects."})
    void recognizesListRequests(String question) {
        assertThat(ResumeProjectService.supports(question)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Which projects used React?", "How many projects are completed?",
            "When were the projects completed?", "Which projects are ongoing?", "Who is the instructor?"})
    void leavesFilteredAndNonListQuestionsAlone(String question) {
        assertThat(ResumeProjectService.supports(question)).isFalse();
    }

    @Test
    void keepsNamesAndDiscardsDescriptionsUnfinishedEntriesAndOtherSections() {
        String resume = """
                Asha Rao
                Education
                B.Tech
                Academic Projects
                Campus Library Portal | Java, PostgreSQL
                Built a library website with search
                City Bus Tracker
                Developed transit maps.
                Plant Monitor (ongoing)
                Certifications
                Data Analytics Foundations
                """;
        doReturn(List.of(chunk("sample.pdf", 1, resume))).when(repository).findProjectChunks(9L);
        String answer = service.answer(QUESTION, "9", sources).orElseThrow();
        assertThat(answer).contains("• Campus Library Portal\n• City Bus Tracker", "does not confirm completion")
                .doesNotContain("Asha", "Education", "Java", "Plant Monitor", "Analytics", "Built");
        assertThat(sources).containsExactly("sample.pdf");
        verifyNoInteractions(chat);
    }

    @Test
    void verifiesEachTitleAgainstTheLegacySectionAndDropsInventedOrUnfinishedOnes() {
        doReturn(List.of(chunk("old.pdf", 1,
                "SKILLS Java PROJECTS Campus Library Portal Built a catalog. City Bus Tracker Built a map. "
                + "Weather Station (in progress) CERTIFICATIONS First Aid"))).when(repository).findProjectChunks(9L);
        modelReturns("- Campus Library Portal\n2. City Bus Tracker\nWeather Station\nFirst Aid\nUnrelated tool");
        assertThat(service.answer(QUESTION, "9", sources).orElseThrow())
                .contains("• Campus Library Portal\n• City Bus Tracker")
                .doesNotContain("First Aid", "Unrelated tool", "Weather Station");
        assertThat(sources).containsExactly("old.pdf");
    }

    @Test
    void restoresNumberedSectionsAcrossChunksAndKeepsResumesSeparate() {
        doReturn(List.of(
                chunk("one.pdf", 3, "PROJECTS\n1. Expense Book"),
                chunk("one.pdf", 4, "2. Course Manager\nSKILLS\nPostgreSQL"),
                chunk("two.pdf", 1, "Personal Projects:\nGarden Map\nEDUCATION\nUniversity"))).when(repository).findProjectChunks(9L);
        String answer = service.answer("List projects", "9", sources).orElseThrow();
        assertThat(answer).contains("one.pdf\n• Expense Book\n• Course Manager", "two.pdf\n• Garden Map")
                .doesNotContain("PostgreSQL", "University");
        assertThat(sources).containsExactly("one.pdf", "two.pdf");
        verifyNoInteractions(chat);
    }

    @Test
    void noProjectDataFallsBackToTheStandardPipeline() {
        doReturn(List.of(
                chunk("memo.pdf", 1, "We plan to start more projects next year."))).when(repository).findProjectChunks(9L);
        assertThat(service.answer(QUESTION, "9", sources)).isEmpty();
        assertThat(sources).isEmpty();
        verifyNoInteractions(chat);
    }

    @Test
    void chunkingRetainsLineBreaksAndRemovesOnlyActualOverlap() {
        String content = "PROJECTS\nAtlas\n" + "details ".repeat(220).stripTrailing() + "\nCoastal Map\n";
        List<String> chunks = new TextChunkingService().chunkText(content);
        assertThat(chunks).hasSize(2);
        assertThat(chunks.getFirst()).startsWith("PROJECTS\nAtlas\n");
        assertThat(TextChunkingService.withoutOverlap(new StringBuilder(chunks.getFirst()), chunks.getLast()))
                .isEqualTo("details ".repeat(22).stripTrailing() + "\nCoastal Map");
    }
}
