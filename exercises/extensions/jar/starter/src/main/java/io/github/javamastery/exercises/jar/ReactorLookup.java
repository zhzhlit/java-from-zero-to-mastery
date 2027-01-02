package io.github.javamastery.exercises.jar;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;

public final class ReactorLookup {
    record Module(String artifactId, Path directory) {}

    private ReactorLookup() {}

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        return run(args, out, err, "ReactorLookup");
    }

    static int run(String[] args, PrintStream out, PrintStream err, String command) {
        throw new UnsupportedOperationException("Find, list or audit Maven exercise pairs against their directories");
    }

    static List<Module> find(Path root, String keyword) throws IOException {
        throw new UnsupportedOperationException("Read the Maven reactor module declarations and search by artifact ID or path");
    }
}
