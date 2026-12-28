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
        if (Files.exists(destination) && Files.isSameFile(destination, manifest)) {
            throw new IOException("Output matches manifest");
        }
        var batch = new DailyLearning.Batch(zone);
        var names = new HashSet<String>();
        try (var reader = Files.newBufferedReader(manifest)) {
            if (!HEADER.equals(reader.readLine())) throw new IOException("Unexpected manifest header");
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\\t", -1);
                if (fields.length != 3 || !fields[0].matches("[A-Za-z0-9_-]+\\.tsv")
                        || !fields[1].matches("[1-9][0-9]{0,8}") || !fields[2].matches("0|[1-9][0-9]{0,8}")) {
                    throw new IOException("Invalid manifest row " + (names.size() + 2));
                }
                String name = fields[0];
                int rows = Integer.parseInt(fields[1]);
                int limit = Integer.parseInt(fields[2]);
                if (limit >= rows || !names.add(name)) throw new IOException("Invalid or duplicate input: " + name);
                Path source = manifest.resolveSibling(name);
                if (!Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS) || Files.isSameFile(source, manifest)) {
                    throw new IOException("Expected an event file: " + name);
                }
                var counts = BatchReplay.readSource(batch, source, destination);
                long actual = counts.accepted() + counts.rejected();
                if (actual != rows || counts.rejected() > limit) {
                    throw new IOException(name + ": rows=" + actual + " expected=" + rows
                            + " rejected=" + counts.rejected() + " limit=" + limit);
                }
            }
        }
        if (names.isEmpty()) throw new IOException("Empty manifest");
        var report = batch.report();
        if (control != null) Reconciliation.verify(report, control);
        DailyLearning.publish(report, destination);
        return report;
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
