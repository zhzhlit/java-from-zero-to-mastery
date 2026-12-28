package io.github.javamastery.exercises.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class BatchPipelineIT {
    @TempDir Path work;
    private Path daily;
    private Path late;
    private Path control;

    record Run(int exit, String diagnostics) {}

    @BeforeEach
    void copyInputs() throws IOException {
        var samples = Path.of(System.getProperty("events.samples"));
        for (var name : List.of("events.tsv", "late.tsv", "batch.tsv", "control.tsv")) {
            Files.copy(samples.resolve(name), work.resolve(name));
        }
        daily = work.resolve("daily report.tsv");
        late = work.resolve("late.tsv");
        control = work.resolve("control.tsv");
    }

    private Run launch() throws IOException, InterruptedException {
        String java = System.getProperty("os.name").toLowerCase(Locale.ROOT).startsWith("windows") ? "java.exe" : "java";
        Path log = work.resolve("run.log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", java).toString(),
                "-jar", System.getProperty("events.jar"), "Asia/Shanghai", daily.getFileName().toString(),
                "batch.tsv", "control.tsv").directory(work.toFile())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(15, TimeUnit.SECONDS), "Daily batch timed out");
            return new Run(process.exitValue(), Files.readString(log));
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
                assertTrue(process.waitFor(5, TimeUnit.SECONDS), "Daily batch did not stop");
            }
        }
    }

    private void assertPublished(String coreMinutes) throws Exception {
        var result = launch();
        assertEquals(0, result.exit(), result.diagnostics());
        assertTrue(result.diagnostics().contains("duplicates=1 rejected=2"), result.diagnostics());
        assertEquals(List.of("day\tcourse_code\tevents\tminutes",
                "2026-01-02\tJAVA-BASICS\t2\t105", "2026-01-02\tJAVA-CORE\t2\t" + coreMinutes),
                Files.readAllLines(daily));
    }

    @Test
    void retriesAfterTruncationWithoutAppendingOrLosingThePublishedReport() throws Exception {
        assertPublished("75");
        byte[] original = Files.readAllBytes(daily);
        byte[] complete = Files.readAllBytes(late);
        Files.write(late, Files.readAllLines(late).subList(0, 2));
        var failure = launch();
        assertNotEquals(0, failure.exit());
        assertTrue(failure.diagnostics().contains("late.tsv: rows=1 expected=2"), failure.diagnostics());
        assertArrayEquals(original, Files.readAllBytes(daily));

        Files.write(late, complete);
        assertPublished("75");
        assertArrayEquals(original, Files.readAllBytes(daily));
    }

    @Test
    void onlyPublishesChangedMinutesAfterIndependentConfirmation() throws Exception {
        assertPublished("75");
        byte[] original = Files.readAllBytes(daily);
        Files.writeString(late, Files.readString(late).replace("Z\t15", "Z\t20"));
        var failure = launch();
        assertNotEquals(0, failure.exit());
        assertTrue(failure.diagnostics().contains("actual events=2 minutes=80"), failure.diagnostics());
        assertArrayEquals(original, Files.readAllBytes(daily));

        Files.writeString(control, Files.readString(control).replace("JAVA-CORE\t2\t75", "JAVA-CORE\t2\t80"));
        assertPublished("80");
    }
}
