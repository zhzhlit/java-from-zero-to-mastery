package io.github.javamastery.exercises.capstone;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public final class CatalogCli {
    private CatalogCli() {}

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length > 0 && "--check".equals(args[0])) {
            return check(args, out, err);
        }
        if (args.length != 2 || args[0].isBlank() || args[1].isBlank()) {
            err.println("Usage: java -jar catalog.jar <input.tsv> <output.tsv>");
            return 2;
        }
        Path source;
        Path target;
        try {
            source = Path.of(args[0]);
            target = Path.of(args[1]);
        } catch (InvalidPathException invalid) {
            err.println("Invalid input or output path");
            return 2;
        }

        // Keep publication rules in the service; this layer reports the outcome.
        CatalogPublication.Result result;
        try {
            result = CatalogPublication.publish(source, target);
        } catch (IOException failure) {
            err.println("Catalog I/O failed: " + failure.getMessage());
            return 4;
        }
        if (!result.published()) {
            return reportRejection(result.preview(), err);
        }
        out.println("Published courses: " + result.preview().courses().size());
        return 0;
    }

    private static int check(String[] args, PrintStream out, PrintStream err) {
        if (args.length != 2 || args[1].isBlank()) {
            err.println("Usage: java -jar catalog.jar --check <input.tsv>");
            return 2;
        }
        CatalogImport.Preview preview;
        try {
            // This branch never receives a destination or calls the publisher.
            preview = CatalogImport.inspectFile(Path.of(args[1]));
        } catch (InvalidPathException invalid) {
            err.println("Invalid input path");
            return 2;
        } catch (IOException failure) {
            err.println("Catalog I/O failed: " + failure.getMessage());
            return 4;
        }
        if (preview.courses().isEmpty()) {
            return reportRejection(preview, err);
        }
        out.println("Validated courses: " + preview.courses().size());
        return 0;
    }

    private static int reportRejection(CatalogImport.Preview preview, PrintStream err) {
        if (preview.issues().isEmpty()) {
            err.println("Catalog is empty; nothing published");
        } else {
            for (var issue : preview.issues()) {
                err.println("Line " + issue.line() + ": " + issue.reason());
            }
        }
        return 3;
    }
}
