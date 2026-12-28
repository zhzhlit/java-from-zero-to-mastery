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
        throw new UnsupportedOperationException("Validate each source against its manifest before publishing once");
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 3) throw new IllegalArgumentException("Expected zone, output and manifest");
        var report = run(ZoneId.of(args[0]), Path.of(args[1]), Path.of(args[2]));
        System.err.println("duplicates=" + report.duplicates() + " rejected=" + report.rejected());
    }
}
