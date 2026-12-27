package io.github.javamastery.exercises.jar;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.jar.Attributes;
import java.util.jar.JarFile;

public final class JarInspector {
    record Report(String mainClass, String startClass, long classes, long nestedJars) {}

    static Report inspect(Path path) throws IOException {
        throw new UnsupportedOperationException("Read the main manifest and count physical archive entries");
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        boolean inspect = args.length == 1 && !args[0].isBlank() && !args[0].equals("--release");
        boolean check = args.length == 3 && args[0].equals("--release")
                && args[1].matches("[89]|1[0-9]|2[01]") && !args[2].isBlank();
        if (!inspect && !check) {
            err.println("Usage: java -jar jar-inspector.jar [--release 8..21] <archive>");
            return 2;
        }
        try {
            if (check) {
                var result = ReleaseCheck.check(Path.of(args[2]), Integer.parseInt(args[1]));
                out.println("Checked: " + result.checked());
                out.println("Incompatible: " + result.incompatible());
                if (result.firstMismatch() != null) out.println("First mismatch: " + result.firstMismatch());
                return result.incompatible() == 0 ? 0 : 3;
            }
            var report = inspect(Path.of(args[0]));
            out.println("Main-Class: " + display(report.mainClass()));
            out.println("Start-Class: " + display(report.startClass()));
            out.println("Class entries: " + report.classes());
            out.println("Nested JARs: " + report.nestedJars());
            return 0;
        } catch (InvalidPathException invalid) {
            err.println("Invalid archive path");
            return 2;
        } catch (IOException failure) {
            err.println("Cannot read archive: " + failure.getMessage());
            return 1;
        }
    }

    private static String display(String name) {
        return name == null || name.isBlank() ? "-" : name;
    }

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }
}
