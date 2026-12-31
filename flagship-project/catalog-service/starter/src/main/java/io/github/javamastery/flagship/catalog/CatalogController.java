package io.github.javamastery.flagship.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class CatalogController {
    record Lesson(String id, String title, int durationMinutes) {}
    record Detail(String code, String title, String level, List<Lesson> lessons) {}

    private final Map<String, Detail> catalog = Map.of(
            "JAVA-BASICS", new Detail("JAVA-BASICS", "Java 基础回顾", "BASICS", List.of(
                    new Lesson("basics-variables", "变量、类型与控制流", 45),
                    new Lesson("basics-methods", "方法、数组与字符串", 60))),
            "JAVA-CORE", new Detail("JAVA-CORE", "Java 核心综合复盘", "CORE", List.of(
                    new Lesson("core-oop", "面向对象建模", 60),
                    new Lesson("core-collections", "集合、泛型与 Stream", 75),
                    new Lesson("core-io-time", "异常、文件与时间 API", 60))));

    CatalogController(ObjectMapper mapper, @Value("${course.catalog.snapshot-file:}") String snapshotFile) {
        // Use the mapper here to prepare the response snapshots once at startup.
    }

    int snapshotCount() {
        throw new UnsupportedOperationException("Count the prepared public course snapshots");
    }

    @GetMapping("/catalog/courses/{code}")
    ResponseEntity<byte[]> detail(@PathVariable("code") String code) {
        throw new UnsupportedOperationException("Return the cached JSON and ETag for a normalized code, or 404");
    }
}
