package io.github.javamastery.exercises.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.HashSet;

public final class BatchManifest {
    static final String HEADER = "file\trows\tmax_rejected";

    static DailyLearning.Report run(ZoneId zone, Path destination, Path manifest) throws IOException {
        return run(zone, destination, manifest, null);
    }

    static DailyLearning.Report run(ZoneId zone, Path destination, Path manifest, Path control) throws IOException {
        if (control != null && Files.exists(destination) && Files.isSameFile(destination, control)) {
            throw new IOException("Output matches control file");
        }
        throw new UnsupportedOperationException("Validate each source against its manifest before publishing once");
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 3 || args.length > 4) {
            throw new IllegalArgumentException("Expected zone, output, manifest and optional control file");
        }
        var report = run(ZoneId.of(args[0]), Path.of(args[1]), Path.of(args[2]),
                args.length == 4 ? Path.of(args[3]) : null);
        System.err.println("duplicates=" + report.duplicates() + " rejected=" + report.rejected());
    }
}
