package io.github.javamastery.flagship.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.lucene.analysis.cjk.CJKAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.SortedDocValuesField;
import org.apache.lucene.document.StoredField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.search.BooleanClause;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.MatchAllDocsQuery;
import org.apache.lucene.search.Sort;
import org.apache.lucene.search.SortField;
import org.apache.lucene.search.TopFieldCollectorManager;
import org.apache.lucene.store.ByteBuffersDirectory;
import org.apache.lucene.util.BytesRef;
import org.apache.lucene.util.IOUtils;
import org.apache.lucene.util.QueryBuilder;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.stereotype.Component;

@Component
@DependsOnDatabaseInitialization
class CourseSearch implements AutoCloseable {
    enum Order { ASC, DESC }

    private static final Sort ASCENDING = new Sort(new SortField("sortCode", SortField.Type.STRING));
    private static final Sort DESCENDING = new Sort(new SortField("sortCode", SortField.Type.STRING, true));

    private final ByteBuffersDirectory directory = new ByteBuffersDirectory();
    private final CJKAnalyzer analyzer = new CJKAnalyzer();
    private final IndexSearcher searcher;

    CourseSearch(CourseRepository courses) throws IOException {
        var config = new IndexWriterConfig(analyzer).setIndexSort(ASCENDING);
        try (var writer = new IndexWriter(directory, config)) {
            for (var course : courses.list()) {
                var document = new Document();
                document.add(new StoredField("code", course.code()));
                document.add(new StoredField("title", course.title()));
                document.add(new StoredField("level", course.level()));
                document.add(new SortedDocValuesField("sortCode", new BytesRef(course.code())));
                document.add(new TextField("content", course.code() + " " + course.title(), Field.Store.NO));
                writer.addDocument(document);
            }
        }
        searcher = new IndexSearcher(DirectoryReader.open(directory));
    }

    CourseData.Page page(String keyword, Order order, int page, int size) throws IOException {
        var query = keyword.isBlank() ? new MatchAllDocsQuery()
                : new QueryBuilder(analyzer).createBooleanQuery("content", keyword, BooleanClause.Occur.MUST);
        int total = query == null ? 0 : searcher.count(query);
        long offset = (page - 1L) * size;
        if (offset >= total) return new CourseData.Page(List.of(), page, size, total);

        var sort = order == Order.DESC ? DESCENDING : ASCENDING;
        int end = (int) Math.min(total, offset + size);
        // count() already supplied the exact total, so sorted segments may terminate early.
        var hits = searcher.search(query, new TopFieldCollectorManager(sort, end, 0)).scoreDocs;
        var fields = searcher.storedFields();
        var items = new ArrayList<CourseData.Summary>();
        for (int i = (int) offset; i < hits.length; i++) {
            var doc = fields.document(hits[i].doc);
            items.add(new CourseData.Summary(doc.get("code"), doc.get("title"), doc.get("level")));
        }
        return new CourseData.Page(items, page, size, total);
    }

    @Override
    public void close() throws IOException {
        IOUtils.close(searcher.getIndexReader(), directory, analyzer);
    }
}
