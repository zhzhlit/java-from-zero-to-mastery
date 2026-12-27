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
        if (report.revision().isBlank() || report.model().isBlank()
                || report.rows().size() != LessonEvaluation.QUESTIONS.size()) {
            throw new IllegalArgumentException("Expected revision, model and the complete question set");
        }
        var evidence = new ArrayList<Decision>();
        var explanations = new ArrayList<Decision>();
        int unavailable = 0;
        for (int i = 0; i < report.rows().size(); i++) {
            var row = report.rows().get(i);
            var example = LessonEvaluation.QUESTIONS.get(i);
            var result = row.result();
            boolean generated = result.status() == LessonExplanation.Status.GENERATED;
            boolean hasText = result.explanation() != null && !result.explanation().isBlank();
            boolean missing = result.status() == LessonExplanation.Status.NOT_FOUND;
            if (!example.question().equals(row.question()) || !List.of(example.points()).equals(row.points())
                    || !LessonEvaluation.score(example, result.evidence()).equals(row.automatic())
                    || result.status() == null || result.evidence().found() == missing
                    || generated != (row.explanationReview() != null)
                    || (generated ? !hasText : result.explanation() != null)) {
                throw new IllegalArgumentException("Inconsistent review: " + example.question());
            }
            evidence.add(row.evidenceReview());
            if (generated) explanations.add(row.explanationReview());
            else if (result.evidence().found()) unavailable++;
        }
        return new Summary(count(evidence), count(explanations), unavailable);
    }

    private static Counts count(List<Decision> decisions) {
        int pending = 0, passed = 0, revise = 0;
        for (var decision : decisions) {
            if (decision == null || decision.verdict() == null) throw new IllegalArgumentException("Missing decision");
            if (decision.verdict() != Verdict.PENDING) {
                if (decision.reviewer().isBlank() || decision.reason().isBlank()
                        || LocalDate.parse(decision.date()).isAfter(LocalDate.now())) {
                    throw new IllegalArgumentException("Expected reviewer, review date and reason");
                }
            }
            switch (decision.verdict()) {
                case PENDING -> pending++;
                case PASS -> passed++;
                case REVISE -> revise++;
            }
        }
        return new Counts(pending, passed, revise);
    }
}
