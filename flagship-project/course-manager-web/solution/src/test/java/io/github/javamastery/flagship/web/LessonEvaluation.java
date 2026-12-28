package io.github.javamastery.flagship.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.core.io.ClassPathResource;

final class LessonEvaluation {
    record Example(String question, String file, boolean exploratory, String... points) {}
    record Score(boolean covered, boolean cited) {}

    static final List<Example> QUESTIONS = List.of(
            new Example("数组下标", "06-arrays.md", false, "从 `0` 开始", "length - 1"),
            new Example("什么是值传递？", "05-methods.md", false, "按值传递", "复制的是引用值"),
            new Example("局部变量", "02-development-environment-and-idea.md", false, "Variables", "Frames"),
            new Example("数组索引从几开始", "06-arrays.md", true, "从 `0` 开始"),
            new Example("星际航行", null, false),
            new Example("如何烘焙面包", null, false));

    static Score score(Example example, LessonAnswers.Answer answer) throws IOException {
        if (example.file() == null) {
            return new Score(!answer.found() && answer.text().contains("未找到"), answer.source() == null);
        }
        if (!answer.found()) return new Score(false, false);
        boolean covered = java.util.Arrays.stream(example.points()).allMatch(answer.text()::contains);
        var source = answer.source();
        if (source == null || !source.path().equals("docs/zh-CN/guide/01-getting-started/" + example.file())) {
            return new Score(covered, false);
        }
        var lines = new ClassPathResource("lessons/" + example.file())
                .getContentAsString(StandardCharsets.UTF_8).lines().toList();
        int line = source.line();
        return new Score(covered, line > 0 && line <= lines.size()
                && lines.get(line - 1).strip().equals(answer.text()));
    }
}
