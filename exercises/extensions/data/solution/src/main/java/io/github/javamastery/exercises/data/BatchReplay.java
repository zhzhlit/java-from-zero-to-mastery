package io.github.javamastery.exercises.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

public final class BatchReplay {
    static DailyLearning.Report run(ZoneId zone, Path destination, List<Path> sources) throws IOException {
        var batch = new DailyLearning.Batch(zone);
        for (Path source : sources) readSource(batch, source, destination);
        var report = batch.report();
        DailyLearning.publish(report, destination);
        return report;
    }

    static EventImport.Totals readSource(DailyLearning.Batch batch, Path source, Path destination) throws IOException {
        try {
            if (Files.exists(destination) && Files.isSameFile(source, destination)) {
                throw new IllegalArgumentException("Output matches input");
            }
            try (var input = Files.newBufferedReader(source)) {
                return batch.read(input, "file=" + source + " ");
            }
        } catch (IOException failure) {
            throw new IOException(source + ": " + failure.getMessage(), failure);
        } catch (IllegalArgumentException conflict) {
            throw new IllegalArgumentException(source + ": " + conflict.getMessage(), conflict);
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 3) throw new IllegalArgumentException("Expected zone, output and one or more inputs");
        var sources = Arrays.stream(args).skip(2).map(Path::of).toList();
        var report = run(ZoneId.of(args[0]), Path.of(args[1]), sources);
        System.err.println("files=" + sources.size() + " duplicates=" + report.duplicates() + " rejected=" + report.rejected());
    }
}
