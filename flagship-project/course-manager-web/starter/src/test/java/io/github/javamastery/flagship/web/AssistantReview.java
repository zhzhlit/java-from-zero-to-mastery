package io.github.javamastery.flagship.web;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

final class AssistantReview {
    enum Verdict { PENDING, PASS, REVISE }
    record Decision(Verdict verdict, String reviewer, String date, String reason) {
        static Decision pending() {
            return new Decision(Verdict.PENDING, "", "", "");
        }
    }
    record Row(String question, List<String> points, LessonExplanation.Result result,
               LessonEvaluation.Score automatic, Decision evidenceReview, Decision explanationReview) {}
    record Report(String revision, String model, List<Row> rows) {}
    record Counts(int pending, int passed, int revise) {}
    record Summary(Counts evidence, Counts explanations, int unavailable) {}

    static Report collect(String revision, String model, LessonExplanation api) throws IOException {
        var rows = new ArrayList<Row>();
        for (var example : LessonEvaluation.QUESTIONS) {
            var result = api.explain(example.question());
            rows.add(new Row(example.question(), List.of(example.points()), result,
                    LessonEvaluation.score(example, result.evidence()), Decision.pending(),
                    result.status() == LessonExplanation.Status.GENERATED ? Decision.pending() : null));
        }
        return new Report(revision, model, rows);
    }

    static Summary summarize(Report report) throws IOException {
        throw new UnsupportedOperationException("Validate the question set and count each review separately");
    }
}
