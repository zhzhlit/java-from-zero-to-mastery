package io.github.javamastery.flagship.web;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.KnnFloatVectorField;
import org.apache.lucene.index.VectorSimilarityFunction;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.KnnFloatVectorQuery;

final class LessonVectors {
    private static final int DIMENSIONS = 512;
    private final Analyzer analyzer;

    LessonVectors(Analyzer analyzer) {
        this.analyzer = analyzer;
    }

    private Set<String> terms(String text) throws IOException {
        var terms = new HashSet<String>();
        try (var tokens = analyzer.tokenStream("text", text.replace("索引", "下标"))) {
            var term = tokens.addAttribute(CharTermAttribute.class);
            tokens.reset();
            while (tokens.incrementToken()) terms.add(term.toString());
            tokens.end();
        }
        return terms;
    }

    private float[] embed(Set<String> terms) {
        throw new UnsupportedOperationException("Encode unique terms in a fixed-width vector");
    }

    void index(Document doc, String text) throws IOException {
        var words = terms(text);
        if (!words.isEmpty()) {
            doc.add(new KnnFloatVectorField("embedding", embed(words), VectorSimilarityFunction.COSINE));
        }
    }

    Document find(IndexSearcher searcher, String phrase) throws IOException {
        throw new UnsupportedOperationException("Search nearest passages and verify term coverage");
    }
}
