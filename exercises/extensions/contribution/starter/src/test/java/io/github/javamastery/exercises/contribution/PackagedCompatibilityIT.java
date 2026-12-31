package io.github.javamastery.exercises.contribution;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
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
}
