package io.github.javamastery.exercises.capstone;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class CatalogPublication {
    public record Result(boolean published, CatalogImport.Preview preview) {}

    private CatalogPublication() {}

    public static Result publish(Path source, Path destination) throws IOException {
        CatalogImport.Preview preview;
        try (var reader = Files.newBufferedReader(source)) {
            preview = CatalogImport.inspect(reader);
        }
        // Valid empty input is distinct from malformed input, but cannot erase the live catalog.
        if (preview.courses().isEmpty()) return new Result(false, preview);

        Path target = destination.toAbsolutePath();
        if (target.getParent() == null) throw new IOException("Expected a file destination");
        Path staging = Files.createTempFile(target.getParent(), ".catalog-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(staging)) {
                for (var course : preview.courses()) {
                    writer.write(course.id() + "\t" + course.title() + "\t" + course.minutes() + "\n");
                }
            }
            Files.move(staging, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException failure) {
            try {
                Files.deleteIfExists(staging);
            } catch (IOException cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
        return new Result(true, preview);
    }
}
