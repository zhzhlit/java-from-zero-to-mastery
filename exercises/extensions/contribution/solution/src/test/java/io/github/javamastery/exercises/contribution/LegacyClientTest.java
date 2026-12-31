package io.github.javamastery.exercises.contribution;

import java.io.IOException;
import java.io.StringWriter;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class LegacyClientTest {
    @TempDir
    Path temp;

    @Test
    void aClientCompiledAgainstTheOldApiUsesTheNewLibrary() throws Exception {
        var stub = Files.writeString(temp.resolve("PageCounts.java"), """
                package io.github.javamastery.exercises.contribution;
                public final class PageCounts {
                    public static int pages(int total, int size) {
                        throw new AssertionError("Compile-time stub was loaded at runtime");
                    }
                }
                """);
        var source = Files.writeString(temp.resolve("LegacyClient.java"), """
                import io.github.javamastery.exercises.contribution.PageCounts;
                public class LegacyClient {
                    public static int count() {
                        return PageCounts.pages(Integer.MAX_VALUE, 2);
                    }
                }
                """);
        var oldApi = Files.createDirectory(temp.resolve("old-api"));
        var client = Files.createDirectory(temp.resolve("client"));
        compile(stub, oldApi, oldApi);
        compile(source, client, oldApi);

        // The child sees the client bytecode; only the parent can supply PageCounts.
        try (var loader = new URLClassLoader(new URL[] { client.toUri().toURL() },
                PageCounts.class.getClassLoader())) {
            var legacy = Class.forName("LegacyClient", true, loader);
            assertEquals(1_073_741_824, legacy.getMethod("count").invoke(null));
        }
    }

    private static void compile(Path source, Path output, Path classpath) throws IOException {
        var compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "The compatibility check requires a JDK");
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        var messages = new StringWriter();
        try (var files = compiler.getStandardFileManager(diagnostics, null, null)) {
            var options = List.of("--release", "21", "-d", output.toString(), "-classpath", classpath.toString());
            var task = compiler.getTask(messages, files, diagnostics, options, null,
                    files.getJavaFileObjects(source));
            assertTrue(task.call(), () -> messages + "\n" + diagnostics.getDiagnostics());
        }
    }
}
