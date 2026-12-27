package io.github.javamastery.flagship.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static io.github.javamastery.flagship.web.AssistantReview.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@org.junit.jupiter.api.Disabled("Complete lesson retrieval, scoring and review first")
class AssistantReviewTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void review(@TempDir Path temp) throws IOException {
        String input = System.getProperty("review.check");
        String output = System.getProperty("review.export");
        if (input != null && output != null) throw new IllegalArgumentException("Choose check or export");
        Path file = temp.resolve("review.json");
        if (input != null) {
            file = Path.of(input);
        } else {
            if (output != null) file = Path.of(output);
            int port = output == null ? 0 : Integer.parseInt(System.getProperty("review.port", "0"));
            String model = port == 0 ? "disabled" : System.getProperty("review.model", "");
            String revision = output == null ? "test" : System.getProperty("review.revision", "");
            if (revision.isBlank()) throw new IllegalArgumentException("Provide review.revision");
            try (var index = new LessonAnswers(); var api = new LessonExplanation(index, mapper, port, model, 5000)) {
                var report = collect(revision, model, api);
                byte[] data = mapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(report);
                Files.write(file, data, StandardOpenOption.CREATE_NEW);
            }
        }
        var saved = mapper.readValue(file.toFile(), Report.class);
        var summary = summarize(saved);
        System.out.printf("%s %s %s%n", saved.revision(), saved.model(), summary);
        if (input == null && output == null) {
            assertEquals(new Counts(6, 0, 0), summary.evidence());
            assertEquals(new Counts(0, 0, 0), summary.explanations());
            assertEquals(4, summary.unavailable());
        }
    }

    @Test
    void separatesHumanDecisionsFromAutomaticScoresAndMissingOutputs() throws IOException {
        var api = mock(LessonExplanation.class);
        try (var index = new LessonAnswers()) {
            for (var example : LessonEvaluation.QUESTIONS) {
                var answer = index.answer(example.question());
                var status = answer.found() ? LessonExplanation.Status.GENERATED : LessonExplanation.Status.NOT_FOUND;
                when(api.explain(example.question())).thenReturn(
                        new LessonExplanation.Result(answer, status, answer.found() ? "示例讲解" : null));
            }
            var report = collect("test", "stub", api);
            var first = report.rows().getFirst();
            var pass = new Decision(Verdict.PASS, "tester", "2020-01-01", "原文覆盖下标范围");
            var revise = new Decision(Verdict.REVISE, "tester", "2020-01-01", "讲解缺少上限");
            report.rows().set(0, new Row(first.question(), first.points(), first.result(), first.automatic(), pass, revise));
            assertEquals(new Summary(new Counts(5, 1, 0), new Counts(3, 0, 1), 0), summarize(report));

            var blank = new Decision(Verdict.PASS, "", "2020-01-01", "");
            report.rows().set(0, new Row(first.question(), first.points(), first.result(), first.automatic(), blank, revise));
            assertThrows(IllegalArgumentException.class, () -> summarize(report));
            report.rows().set(0, report.rows().get(1));
            assertThrows(IllegalArgumentException.class, () -> summarize(report));
            report.rows().removeLast();
            assertThrows(IllegalArgumentException.class, () -> summarize(report));
        }
    }
}
