package io.github.javamastery.flagship.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.apache.lucene.analysis.cjk.CJKAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StoredField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.util.IOUtils;
import org.apache.lucene.util.QueryBuilder;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class LessonAnswers implements AutoCloseable {
    record Source(String lesson, String section, String path, int line) {}
    record Answer(boolean found, String text, Source source) {}
    private static final Answer UNKNOWN = new Answer(false, "入门课程中未找到对应原文，请换用更具体的关键词。", null);
    private static final Set<String> SKIP = Set.of("学习目标", "前置知识", "分级练习", "面试与复习题", "下一步");
    private final CJKAnalyzer analyzer = new CJKAnalyzer();
    private final LessonVectors vectors = new LessonVectors(analyzer);
    private final ByteBuffersDirectory directory = new ByteBuffersDirectory();
    private final IndexSearcher searcher;

    LessonAnswers() throws IOException {
        var resources = new PathMatchingResourcePatternResolver().getResources("classpath*:lessons/0?-*.md");
        if (resources.length != 8) throw new IOException("Expected eight introductory lessons");
        try (var writer = new IndexWriter(directory, new IndexWriterConfig(analyzer))) {
            for (var resource : resources) index(writer, resource);
        }
        searcher = new IndexSearcher(DirectoryReader.open(directory));
    }

    private void index(IndexWriter writer, Resource resource) throws IOException {
        var lines = resource.getContentAsString(StandardCharsets.UTF_8).lines().toList();
        String lesson = null;
        String section = null;
        boolean fenced = false;
        boolean skip = true;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).strip();
            if (line.startsWith("```")) {
                fenced = !fenced;
            } else if (fenced || line.isEmpty()) {
                continue;
            } else if (line.startsWith("# ")) {
                lesson = line.substring(2);
            } else if (line.startsWith("## ")) {
                section = line.substring(3).replaceFirst("^[0-9]+\\. ", "");
                skip = SKIP.contains(section);
            } else if (line.startsWith("### ")) {
                section = line.substring(4);
            } else if (!skip && lesson != null && line.length() <= 500 && !line.contains("](")
                    && !line.startsWith("|") && !line.startsWith("#") && !line.endsWith("？")) {
                var doc = new Document();
                doc.add(new TextField("text", line, Field.Store.YES));
                vectors.index(doc, line);
                doc.add(new StoredField("lesson", lesson));
                doc.add(new StoredField("section", section));
                doc.add(new StoredField("file", resource.getFilename()));
                doc.add(new StoredField("line", i + 1));
                writer.addDocument(doc);
            }
        }
    }

    @GetMapping("/api/courses/catalog/answers")
    Answer answer(@RequestParam("q") String question) throws IOException {
        if (question.isBlank() || question.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use 1-100 characters");
        }
        String phrase = question.strip().replaceFirst("[?？]+$", "")
                .replaceFirst("^什么是", "").replaceFirst("(是什么|是什么意思)$", "").strip();
        if (phrase.length() < 2) return UNKNOWN;
        var query = new QueryBuilder(analyzer).createPhraseQuery("text", phrase);
        if (query == null) return UNKNOWN;
        var hits = searcher.search(query, 1).scoreDocs;
        var doc = hits.length == 0 ? vectors.find(searcher, phrase) : searcher.storedFields().document(hits[0].doc);
        if (doc == null) return UNKNOWN;
        var source = new Source(doc.get("lesson"), doc.get("section"),
                "docs/zh-CN/guide/01-getting-started/" + doc.get("file"),
                doc.getField("line").numericValue().intValue());
        return new Answer(true, doc.get("text"), source);
    }

    @Override
    public void close() throws IOException {
        IOUtils.close(searcher.getIndexReader(), directory, analyzer);
    }
}
