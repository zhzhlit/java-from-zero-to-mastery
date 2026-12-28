package io.github.javamastery.exercises.data;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

public final class BatchReplay {
    static DailyLearning.Report run(ZoneId zone, Path destination, List<Path> sources) throws IOException {
        throw new UnsupportedOperationException("Share one daily accumulator across files and publish once");
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 3) throw new IllegalArgumentException("Expected zone, output and one or more inputs");
        var sources = Arrays.stream(args).skip(2).map(Path::of).toList();
        var report = run(ZoneId.of(args[0]), Path.of(args[1]), sources);
        System.err.println("files=" + sources.size() + " duplicates=" + report.duplicates() + " rejected=" + report.rejected());
    }
}
