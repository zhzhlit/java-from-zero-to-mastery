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
        try (var jar = new JarFile(path.toFile())) {
            var manifest = jar.getManifest();
            var attributes = manifest == null ? new Attributes() : manifest.getMainAttributes();
            long classes = 0;
            long nestedJars = 0;
            var entries = jar.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (entry.isDirectory()) continue;
                if (entry.getName().endsWith(".class")) classes++;
                if (entry.getName().endsWith(".jar")) nestedJars++;
            }
            return new Report(attributes.getValue(Attributes.Name.MAIN_CLASS),
                    attributes.getValue("Start-Class"), classes, nestedJars);
        }
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length != 1 || args[0].isBlank()) {
            err.println("Usage: java -jar jar-inspector.jar <archive>");
            return 2;
        }
        try {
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
