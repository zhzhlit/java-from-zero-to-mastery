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
        var vector = new float[DIMENSIONS];
        for (String term : terms) vector[Math.floorMod(term.hashCode(), DIMENSIONS)] = 1;
        return vector;
    }

    void index(Document doc, String text) throws IOException {
        var words = terms(text);
        if (!words.isEmpty()) {
            doc.add(new KnnFloatVectorField("embedding", embed(words), VectorSimilarityFunction.COSINE));
        }
    }

    Document find(IndexSearcher searcher, String phrase) throws IOException {
        var words = terms(phrase);
        if (words.size() < 4) return null;
        var query = new KnnFloatVectorQuery("embedding", embed(words), 5);
        for (var hit : searcher.search(query, 5).scoreDocs) {
            var doc = searcher.storedFields().document(hit.doc);
            // Verify actual terms: unrelated words can share a vector slot.
            var shared = terms(doc.get("text"));
            shared.retainAll(words);
            if (shared.size() >= 4 && shared.size() * 3 >= words.size() * 2) return doc;
        }
        return null;
    }
}
