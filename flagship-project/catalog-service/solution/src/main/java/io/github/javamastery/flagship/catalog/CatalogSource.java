package io.github.javamastery.flagship.catalog;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.cfg.CoercionAction;
import com.fasterxml.jackson.databind.cfg.CoercionInputShape;
import com.fasterxml.jackson.databind.type.LogicalType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;

final class CatalogSource {
    private static final int MAX_BYTES = 1024 * 1024;
    private static final Pattern COURSE_CODE = Pattern.compile("[A-Z0-9_-]{1,32}");
    private static final Pattern LESSON_ID = Pattern.compile("[A-Za-z0-9_-]{1,48}");

    private CatalogSource() {}

    static List<CatalogController.Detail> read(ObjectMapper mapper, Path file) throws IOException {
        if (!Files.isRegularFile(file)) throw new IOException("Expected a catalog snapshot file: " + file);
        byte[] json;
        try (var input = Files.newInputStream(file)) {
            // Bound the read itself instead of trusting a prior file size observation.
            json = input.readNBytes(MAX_BYTES + 1);
        }
        if (json.length > MAX_BYTES) throw new IOException("Catalog snapshot exceeds 1 MiB");
        var readerMapper = mapper.copy();
        readerMapper.coercionConfigFor(LogicalType.Integer).setCoercion(CoercionInputShape.String, CoercionAction.Fail);
        CatalogController.Detail[] details = readerMapper.readerFor(CatalogController.Detail[].class)
                .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .without(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
                .with(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
                .readValue(json);
        if (details == null || details.length == 0) throw new IOException("Catalog snapshot must contain courses");
        var codes = new HashSet<String>();
        for (int index = 0; index < details.length; index++) {
            var course = details[index];
            if (course == null || course.code() == null || !COURSE_CODE.matcher(course.code()).matches()
                    || blank(course.title()) || blank(course.level()) || course.lessons() == null) {
                throw new IOException("Invalid course at entry " + (index + 1));
            }
            if (!codes.add(course.code())) throw new IOException("Duplicate course code: " + course.code());
            var ids = new HashSet<String>();
            for (var lesson : course.lessons()) {
                if (lesson == null || lesson.id() == null || !LESSON_ID.matcher(lesson.id()).matches()
                        || blank(lesson.title()) || lesson.durationMinutes() <= 0 || !ids.add(lesson.id())) {
                    throw new IOException("Invalid or duplicate lesson in course " + course.code());
                }
            }
        }
        return List.of(details);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
