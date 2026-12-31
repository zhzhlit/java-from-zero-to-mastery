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
        throw new UnsupportedOperationException("Map arguments and publication results to the command contract");
    }
}
