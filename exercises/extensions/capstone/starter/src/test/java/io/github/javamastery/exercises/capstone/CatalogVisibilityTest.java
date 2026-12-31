package io.github.javamastery.exercises.capstone;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

@Disabled("Complete atomic publication and the snapshot comparison first")
class CatalogVisibilityTest {
    @TempDir Path work;

    @Test
    void readersOnlyObserveCompleteFileVersionsDuringReplacement() throws Exception {
        String first = catalog("Java", 30);
        String second = catalog("SQL", 45);
        Path firstSource = Files.writeString(work.resolve("first.tsv"), first);
        Path secondSource = Files.writeString(work.resolve("second.tsv"), second);
        Path live = work.resolve("live.tsv");
        assertTrue(CatalogPublication.publish(firstSource, live).published());

        var readerReady = new CountDownLatch(1);
        var finished = new AtomicBoolean();
        try (var worker = Executors.newSingleThreadExecutor()) {
            var read = worker.submit(() -> {
                try {
                    assertWholeSnapshot(live, first, second);
                } finally {
                    readerReady.countDown();
                }
                while (!finished.get() && !Thread.currentThread().isInterrupted()) {
                    assertWholeSnapshot(live, first, second);
                }
                return null;
            });
            try {
                assertTrue(readerReady.await(5, TimeUnit.SECONDS), "Reader never opened the live catalog");
                for (int round = 0; round < 31; round++) {
                    var source = round % 2 == 0 ? secondSource : firstSource;
                    assertTrue(CatalogPublication.publish(source, live).published());
                }
            } finally {
                finished.set(true);
            }
            // A failed read must fail the test, not disappear in the worker thread.
            read.get(5, TimeUnit.SECONDS);
        }
        assertEquals(second, Files.readString(live));
    }

    private static void assertWholeSnapshot(Path live, String first, String second) throws IOException {
        throw new UnsupportedOperationException("Read the live path and reject nonmatching snapshots");
    }

    private static String catalog(String title, int minutes) {
        return IntStream.range(0, 128)
                .mapToObj(id -> id + "\t" + title + " " + id + "\t" + minutes + "\n")
                .collect(Collectors.joining());
    }
}
