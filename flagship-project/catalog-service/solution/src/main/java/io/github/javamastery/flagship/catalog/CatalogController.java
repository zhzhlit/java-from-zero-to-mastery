package io.github.javamastery.flagship.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CatalogController {
    record Lesson(String id, String title, int durationMinutes) {}
    record Detail(String code, String title, String level, List<Lesson> lessons) {}
    private record Snapshot(byte[] json, String etag, Set<String> lessonIds) {}

    private static final List<Detail> COURSES = List.of(
            new Detail("JAVA-BASICS", "Java 基础回顾", "BASICS", List.of(
                    new Lesson("basics-variables", "变量、类型与控制流", 45),
                    new Lesson("basics-methods", "方法、数组与字符串", 60))),
            new Detail("JAVA-CORE", "Java 核心综合复盘", "CORE", List.of(
                    new Lesson("core-oop", "面向对象建模", 60),
                    new Lesson("core-collections", "集合、泛型与 Stream", 75),
                    new Lesson("core-io-time", "异常、文件与时间 API", 60))));

    private final Map<String, Snapshot> catalog;

    CatalogController(ObjectMapper mapper, @Value("${course.catalog.snapshot-file:}") String snapshotFile)
            throws IOException, NoSuchAlgorithmException {
        var courses = snapshotFile.isBlank() ? COURSES : CatalogSource.read(mapper, Path.of(snapshotFile));
        var snapshots = new HashMap<String, Snapshot>();
        var digest = MessageDigest.getInstance("SHA-256");
        for (Detail course : courses) {
            // Derive the validator from the same immutable bytes that the endpoint serves.
            byte[] json = mapper.writeValueAsBytes(course);
            String etag = "W/\"" + HexFormat.of().formatHex(digest.digest(json)) + "\"";
            var lessonIds = course.lessons().stream().map(Lesson::id).collect(Collectors.toUnmodifiableSet());
            snapshots.put(course.code(), new Snapshot(json, etag, lessonIds));
        }
        catalog = Map.copyOf(snapshots);
    }

    int snapshotCount() {
        return catalog.size();
    }

    Map<String, Set<String>> identities() {
        return catalog.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> entry.getValue().lessonIds()));
    }

    @GetMapping(value = "/catalog/courses/{code}", produces = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<byte[]> detail(@PathVariable("code") String code) {
        Snapshot snapshot = catalog.get(code.strip().toUpperCase(Locale.ROOT));
        if (snapshot == null) return ResponseEntity.notFound().build();
        // Spring MVC evaluates the conditional GET before writing the response body.
        return ResponseEntity.ok().eTag(snapshot.etag()).contentType(MediaType.APPLICATION_JSON).body(snapshot.json());
    }
}
