package io.github.javamastery.exercises.modularity;

import io.github.javamastery.exercises.modularity.api.Course;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.StandardLocation;
import javax.tools.ToolProvider;
import java.lang.module.ModuleDescriptor;
import java.lang.module.ModuleFinder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Disabled("完成目录实现、requires transitive 和 exports 后启用")
class ModularityBasicsTest {
    private static final String MODULE = "io.github.javamastery.exercises.modularity";
    private static final String API = MODULE + ".api";

    @TempDir
    Path tempDir;

    @Test
    void validatesCourseValues() {
        assertEquals(200, new Course(1, "x".repeat(200)).title().length());
        assertThrows(IllegalArgumentException.class, () -> new Course(0, "Java"));
        assertThrows(IllegalArgumentException.class, () -> new Course(-1, "Java"));
        assertThrows(IllegalArgumentException.class, () -> new Course(1, " "));
        assertThrows(IllegalArgumentException.class, () -> new Course(1, "x".repeat(201)));
        assertThrows(NullPointerException.class, () -> new Course(1, null));
    }

    @Test
    void handlesEmptyCatalogAndPositiveLookup() {
        var empty = Catalogs.inMemory(List.of());
        assertTrue(empty.all().isEmpty());
        assertTrue(empty.find(1).isEmpty());
        var course = new Course(1, "Java");
        var catalog = Catalogs.inMemory(List.of(course));
        assertEquals(course, catalog.find(1).orElseThrow());
        assertTrue(catalog.find(2).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> catalog.find(0));
        assertThrows(IllegalArgumentException.class, () -> catalog.find(-1));
    }

    @Test
    void copiesInputAndPreservesOrderWithoutExposingMutableList() {
        var courses = new ArrayList<>(List.of(new Course(2, "JVM"), new Course(1, "Java")));
        var catalog = Catalogs.inMemory(courses);
        courses.clear();
        assertEquals(List.of(2L, 1L), catalog.all().stream().map(Course::id).toList());
        assertThrows(UnsupportedOperationException.class, () -> catalog.all().clear());
    }

    @Test
    void rejectsDuplicateIdsAndNullInputs() {
        assertThrows(NullPointerException.class, () -> Catalogs.inMemory(null));
        assertThrows(NullPointerException.class, () -> Catalogs.inMemory(Arrays.asList(new Course(1, "Java"), null)));
        assertThrows(IllegalArgumentException.class,
                () -> Catalogs.inMemory(List.of(new Course(1, "Java"), new Course(1, "JVM"))));
    }

    @Test
    void describesOnlyPublicExportsAndTransitiveApiReadability() throws Exception {
        var descriptor = ModuleFinder.of(locationOf(Catalogs.class)).find(MODULE).orElseThrow().descriptor();
        assertFalse(descriptor.isAutomatic());
        assertFalse(descriptor.isOpen());
        assertTrue(descriptor.opens().isEmpty());
        assertEquals(Set.of(MODULE), descriptor.exports().stream().map(ModuleDescriptor.Exports::source)
                .collect(Collectors.toSet()));
        assertTrue(descriptor.requires().stream().anyMatch(requirement -> requirement.name().equals(API)
                && requirement.modifiers().contains(ModuleDescriptor.Requires.Modifier.TRANSITIVE)));
    }

    @Test
    void consumerCanUseExportedFactoryAndApiThroughTransitiveRequires() throws Exception {
        var compilation = compileConsumer(MODULE, """
                package consumer;
                import io.github.javamastery.exercises.modularity.Catalogs;
                import io.github.javamastery.exercises.modularity.api.Course;
                import io.github.javamastery.exercises.modularity.api.CourseCatalog;
                public class Consumer {
                    public CourseCatalog catalog() {
                        return Catalogs.inMemory(java.util.List.of(new Course(1, "Java")));
                    }
                }
                """);
        assertTrue(compilation.success(), compilation.errors().toString());
    }

    @Test
    void consumerCannotImportPublicClassFromUnexportedInternalPackage() throws Exception {
        var compilation = compileConsumer(MODULE, """
                package consumer;
                import io.github.javamastery.exercises.modularity.internal.ListCourseCatalog;
                public class Consumer {
                    public Object catalog() { return new ListCourseCatalog(java.util.List.of()); }
                }
                """);
        assertFalse(compilation.success());
        assertTrue(compilation.errors().contains("compiler.err.package.not.visible"), compilation.errors().toString());
    }

    @Test
    void apiOnlyConsumerCannotReadImplementationModule() throws Exception {
        var compilation = compileConsumer(API, """
                package consumer;
                import io.github.javamastery.exercises.modularity.Catalogs;
                public class Consumer {
                    public Object catalog() { return Catalogs.inMemory(java.util.List.of()); }
                }
                """);
        assertFalse(compilation.success());
        assertTrue(compilation.errors().contains("compiler.err.package.not.visible"), compilation.errors().toString());
    }

    private Compilation compileConsumer(String dependency, String source) throws Exception {
        var compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "A full JDK 21 is required");
        Path sources = Files.createDirectory(tempDir.resolve("sources"));
        Path output = Files.createDirectory(tempDir.resolve("classes"));
        Path descriptor = sources.resolve("module-info.java");
        Path consumer = sources.resolve("Consumer.java");
        Files.writeString(descriptor, "module learning.consumer { requires " + dependency + "; }", StandardCharsets.UTF_8);
        Files.writeString(consumer, source, StandardCharsets.UTF_8);
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        try (var files = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            files.setLocationFromPaths(StandardLocation.MODULE_PATH,
                    List.of(locationOf(Catalogs.class), locationOf(Course.class)));
            files.setLocationFromPaths(StandardLocation.CLASS_PATH, List.of());
            files.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(output));
            boolean success = compiler.getTask(null, files, diagnostics, List.of("--release", "21", "-proc:none"),
                    null, files.getJavaFileObjectsFromPaths(List.of(descriptor, consumer))).call();
            var errors = diagnostics.getDiagnostics().stream().filter(d -> d.getKind() == Diagnostic.Kind.ERROR)
                    .map(Diagnostic::getCode).toList();
            return new Compilation(success, errors);
        }
    }

    private static Path locationOf(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI());
    }

    private record Compilation(boolean success, List<String> errors) {
    }
}
