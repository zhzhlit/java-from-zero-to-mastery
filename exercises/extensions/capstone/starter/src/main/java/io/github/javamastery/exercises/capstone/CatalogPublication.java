package io.github.javamastery.exercises.capstone;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class CatalogPublication {
    public record Result(boolean published, CatalogImport.Preview preview) {}

    private CatalogPublication() {}

    public static Result publish(Path source, Path destination) throws IOException {
        throw new UnsupportedOperationException("Publish a complete nonempty catalog through an atomic move");
    }
}
