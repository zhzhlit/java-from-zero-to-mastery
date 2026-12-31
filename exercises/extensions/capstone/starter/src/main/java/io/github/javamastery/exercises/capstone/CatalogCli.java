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
        if (args.length > 0 && "--diff".equals(args[0])) {
            return diff(args, out, err);
        }
        throw new UnsupportedOperationException("Map arguments and publication results to the command contract");
    }

    private static int check(String[] args, PrintStream out, PrintStream err) {
        throw new UnsupportedOperationException("Validate the source without resolving a publication destination");
    }

    private static int diff(String[] args, PrintStream out, PrintStream err) {
        throw new UnsupportedOperationException("Validate both catalogs and report changes without publishing");
    }
}
