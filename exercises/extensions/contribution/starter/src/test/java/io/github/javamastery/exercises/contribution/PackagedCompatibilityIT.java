package io.github.javamastery.exercises.contribution;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Disabled("Complete the isolated JAR check after the legacy client exercise")
class PackagedCompatibilityIT {
    @TempDir
    Path temp;

    @Test
    void oldClientRunsWithOnlyThePackagedLibrary() throws Exception {
        var jar = Path.of(System.getProperty("pagination.jar")).toAbsolutePath();
        assertTrue(Files.isRegularFile(jar), () -> "Missing packaged library: " + jar);
        var client = LegacyClientTest.compileClient(temp);

        throw new UnsupportedOperationException("Load the packaged JAR without access to the Maven test classpath");
    }

    @Test
    @org.junit.jupiter.api.Disabled("Complete the negative JAR fixtures first")
    void reportsMissingPackagedClassEvenWhenTheTestClasspathHasIt() throws Exception {
        var client = LegacyClientTest.compileClient(temp);
        var jar = writeJar(null);

        var error = assertThrows(InvocationTargetException.class, () -> runFromJar(client, jar));
        var missing = assertInstanceOf(NoClassDefFoundError.class, error.getCause());
        assertInstanceOf(ClassNotFoundException.class, missing.getCause());
    }

    @Test
    @org.junit.jupiter.api.Disabled("Complete the negative JAR fixtures first")
    void reportsRemovedIntDescriptorEvenWhenTheLongMethodExists() throws Exception {
        var client = LegacyClientTest.compileClient(temp);
        var jar = writeJar(compileLongOnlyLibrary());

        var error = assertThrows(InvocationTargetException.class, () -> runFromJar(client, jar));
        assertInstanceOf(NoSuchMethodError.class, error.getCause());
    }

    private Object runFromJar(Path client, Path jar) throws Exception {
        throw new UnsupportedOperationException("Share the isolated JAR loader with the positive test");
    }

    private Path compileLongOnlyLibrary() throws IOException {
        var fixture = Files.createDirectory(temp.resolve("long-only"));
        var source = Files.writeString(fixture.resolve("PageCounts.java"), """
                package io.github.javamastery.exercises.contribution;
                public final class PageCounts {
                    public static long pages(long total, int size) {
                        throw new AssertionError("Old bytecode must not call the long overload");
                    }
                }
                """);
        LegacyClientTest.compile(source, fixture, fixture);
        return fixture.resolve("io/github/javamastery/exercises/contribution/PageCounts.class");
    }

    private Path writeJar(Path entry) throws IOException {
        throw new UnsupportedOperationException("Write an empty JAR or include the compiled class at its binary path");
    }
}
