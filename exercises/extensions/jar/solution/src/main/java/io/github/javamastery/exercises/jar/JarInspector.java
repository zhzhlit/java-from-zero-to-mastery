package io.github.javamastery.exercises.jar;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Arrays;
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
        if (args.length > 0 && "--reactor".equals(args[0])) {
            return ReactorLookup.run(Arrays.copyOfRange(args, 1, args.length), out, err,
                    "java -jar jar-inspector.jar --reactor");
        }
        String file = args.length == 0 ? "" : args[args.length - 1];
        boolean boot = args.length == 4 && args[2].equals("--boot-libs");
        boolean check = (args.length == 3 || boot) && args[0].equals("--release")
                && args[1].matches("[89]|1[0-9]|2[01]");
        if (file.isBlank() || file.equals("--boot-libs") || file.equals("--release") || (args.length != 1 && !check)) {
            err.println("Usage: java -jar jar-inspector.jar [--release 8..21 [--boot-libs]] <archive>");
            err.println("   or: java -jar jar-inspector.jar --reactor [--pair] <repo-root> <keyword>");
            err.println("   or: java -jar jar-inspector.jar --reactor --list-pairs <repo-root> [keyword]");
            err.println("   or: java -jar jar-inspector.jar --reactor --check-pairs <repo-root> <relative-directory>");
            return 2;
        }
        try {
            if (check) {
                int release = Integer.parseInt(args[1]);
                var path = Path.of(file);
                var result = boot ? ReleaseCheck.checkBoot(path, release) : ReleaseCheck.check(path, release);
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
