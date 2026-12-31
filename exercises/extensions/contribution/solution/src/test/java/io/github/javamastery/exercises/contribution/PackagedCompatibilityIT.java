package io.github.javamastery.exercises.contribution;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class PackagedCompatibilityIT {
    @TempDir
    Path temp;

    @Test
    void oldClientRunsWithOnlyThePackagedLibrary() throws Exception {
        var jar = Path.of(System.getProperty("pagination.jar")).toAbsolutePath();
        assertTrue(Files.isRegularFile(jar), () -> "Missing packaged library: " + jar);
        var client = LegacyClientTest.compileClient(temp);

        // Start at the platform loader so target/classes cannot hide a missing JAR entry.
        try (var library = new URLClassLoader(new URL[] { jar.toUri().toURL() },
                ClassLoader.getPlatformClassLoader())) {
            assertEquals(1_073_741_824, LegacyClientTest.runClient(client, library));
        }
    }
}
