package io.github.javamastery.exercises.jar;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

public final class ReactorLookup {
    private static final String MAVEN = "http://maven.apache.org/POM/4.0.0";
    record Module(String artifactId, Path directory) {}
    private record Pair(Path topic, Module starter, Module solution) {}

    private ReactorLookup() {}

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        return run(args, out, err, "ReactorLookup");
    }

    static int run(String[] args, PrintStream out, PrintStream err, String command) {
        boolean paired = args.length > 0 && "--pair".equals(args[0]);
        boolean inventory = args.length > 0 && "--list-pairs".equals(args[0]);
        boolean audit = args.length > 0 && "--check-pairs".equals(args[0]);
        int offset = paired || inventory || audit ? 1 : 0;
        boolean omittedKeyword = inventory && args.length == 2;
        if ((!omittedKeyword && args.length != offset + 2) || args[offset].isBlank()
                || !omittedKeyword && args[offset + 1].isBlank()) {
            err.println("Usage: " + command + " [--pair] <repo-root> <keyword>");
            err.println("   or: " + command + " --list-pairs <repo-root> [keyword]");
            err.println("   or: " + command + " --check-pairs <repo-root> <relative-directory>");
            return 2;
        }
        try {
            Path root = Path.of(args[offset]);
            String keyword = omittedKeyword ? "" : args[offset + 1];
            if (audit) return auditPairs(root, Path.of(keyword), out, err);
            if (paired || inventory) return reportPairs(scan(root), keyword, inventory, out, err);
            var modules = find(root, keyword);
            if (modules.isEmpty()) {
                err.println("No matching Maven modules");
                return 3;
            }
            modules.forEach(module -> out.println(module.artifactId() + "\t" + module.directory()));
            return 0;
        } catch (IOException | InvalidPathException failure) {
            err.println("Cannot read Maven reactor: " + failure.getMessage());
            return 4;
        }
    }

    static List<Module> find(Path root, String keyword) throws IOException {
        String term = keyword.strip().toLowerCase(Locale.ROOT);
        return scan(root).stream().filter(module -> matches(module, term)).toList();
    }

    private static int auditPairs(Path root, Path scope, PrintStream out, PrintStream err) throws IOException {
        Path base = root.toRealPath();
        Path directory = base.resolve(scope).normalize();
        if (scope.isAbsolute() || !directory.startsWith(base)) {
            err.println("Expected an audit directory relative to the repository");
            return 2;
        }
        if (Files.notExists(directory, LinkOption.NOFOLLOW_LINKS)) {
            err.println("No Maven exercise modules in " + scope);
            return 3;
        }
        Path auditRoot = directory.toRealPath();
        if (!auditRoot.startsWith(base) || !Files.isDirectory(auditRoot)) {
            err.println("Expected an audit directory inside the repository");
            return 2;
        }
        var declared = new HashSet<Path>();
        var topics = new TreeSet<Path>(Comparator.comparing(ReactorLookup::portablePath));
        for (var module : scan(base)) {
            Path path = base.resolve(module.directory()).normalize();
            declared.add(path);
            if (path.equals(base) || !path.startsWith(auditRoot)) continue;
            String side = path.getFileName().toString();
            if ("starter".equals(side) || "solution".equals(side)) {
                topics.add(path.getParent());
            }
        }
        discoverTopics(auditRoot, topics);
        if (topics.isEmpty()) {
            err.println("No Maven exercise modules in " + scope);
            return 3;
        }

        var problems = new ArrayList<String>();
        for (var topic : topics) {
            String relative = portablePath(base.relativize(topic));
            if (relative.isEmpty()) relative = ".";
            for (var side : List.of("starter", "solution")) {
                if (!declared.contains(topic.resolve(side))) {
                    problems.add(relative + ": missing reactor module " + side);
                }
            }
            Path readme = topic.resolve("README.md");
            if (!Files.isRegularFile(readme) || !readme.toRealPath().startsWith(base)) {
                problems.add(relative + ": missing repository README.md");
            }
        }
        if (!problems.isEmpty()) {
            problems.forEach(err::println);
            return 6;
        }
        out.println("Verified exercise pairs: " + topics.size());
        return 0;
    }

    private static void discoverTopics(Path directory, Set<Path> topics) throws IOException {
        Files.walkFileTree(directory, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path folder, BasicFileAttributes attributes) {
                String name = folder.getFileName() == null ? "" : folder.getFileName().toString();
                if (name.equals("starter") || name.equals("solution")) {
                    if (Files.isRegularFile(folder.resolve("pom.xml"), LinkOption.NOFOLLOW_LINKS)) {
                        topics.add(folder.getParent());
                    }
                    return FileVisitResult.SKIP_SUBTREE;
                }
                // Build output and source trees are not exercise topics.
                if (name.startsWith(".") || name.equals("target") || name.equals("src") || name.equals("node_modules")) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static int reportPairs(List<Module> modules, String keyword, boolean inventory, PrintStream out, PrintStream err)
            throws IOException {
        String term = keyword.strip().toLowerCase(Locale.ROOT);
        var byDirectory = new HashMap<Path, Module>();
        var idCounts = new HashMap<String, Integer>();
        for (var module : modules) {
            byDirectory.put(module.directory(), module);
            idCounts.merge(module.artifactId(), 1, Integer::sum);
        }
        var pairs = new ArrayList<Pair>();
        for (var starter : modules) {
            Path directory = starter.directory();
            if (!directory.getFileName().toString().equals("starter")) continue;
            // An adjacent directory counts only if its POM is in the scanned reactor.
            Module solution = byDirectory.get(directory.resolveSibling("solution"));
            if (solution == null) continue;
            Path topic = directory.getParent() == null ? Path.of(".") : directory.getParent();
            Module aggregator = byDirectory.get(topic);
            if (matches(starter, term) || matches(solution, term) || aggregator != null && matches(aggregator, term)) {
                pairs.add(new Pair(topic, starter, solution));
            }
        }
        if (pairs.isEmpty()) {
            err.println("No matching starter/solution pair");
            return 3;
        }
        if (inventory) {
            writeInventory(pairs, idCounts, out);
            return 0;
        }
        if (pairs.size() > 1) {
            err.println("Multiple matching starter/solution pairs:");
            pairs.forEach(pair -> err.println(pair.topic()));
            return 5;
        }
        Pair pair = pairs.getFirst();
        out.println("starter\t" + selector(pair.starter(), idCounts) + "\t" + pair.starter().directory());
        out.println("solution\t" + selector(pair.solution(), idCounts) + "\t" + pair.solution().directory());
        return 0;
    }

    private static void writeInventory(List<Pair> pairs, Map<String, Integer> idCounts, PrintStream out) throws IOException {
        pairs.sort(Comparator.comparing(pair -> portablePath(pair.topic())));
        var rows = new ArrayList<String>(pairs.size());
        for (var pair : pairs) {
            var cells = List.of(portablePath(pair.topic()), selector(pair.starter(), idCounts), selector(pair.solution(), idCounts));
            // Validate the entire report before writing so a failed query never returns partial TSV.
            if (cells.stream().anyMatch(cell -> cell.chars().anyMatch(c -> c == '\t' || c == '\r' || c == '\n'))) {
                throw new IOException("A module name cannot be represented as a TSV field");
            }
            rows.add(String.join("\t", cells));
        }
        out.println("topic\tstarterSelector\tsolutionSelector");
        rows.forEach(out::println);
    }

    private static String selector(Module module, Map<String, Integer> idCounts) {
        return idCounts.get(module.artifactId()) == 1 ? ":" + module.artifactId() : module.directory().toString();
    }

    private static boolean matches(Module module, String term) {
        String path = portablePath(module.directory());
        return module.artifactId().toLowerCase(Locale.ROOT).contains(term)
                || path.toLowerCase(Locale.ROOT).contains(term);
    }

    private static String portablePath(Path path) {
        return path.toString().replace(File.separatorChar, '/');
    }

    private static List<Module> scan(Path root) throws IOException {
        Path base = root.toRealPath();
        var pending = new ArrayDeque<Path>();
        pending.add(base.resolve("pom.xml"));
        var visited = new HashSet<Path>();
        var modules = new ArrayList<Module>();

        while (!pending.isEmpty()) {
            Path pom = pending.remove().toRealPath();
            if (!pom.startsWith(base) || !Files.isRegularFile(pom)) {
                throw new IOException("Expected POM file inside the repository: " + pom);
            }
            if (!visited.add(pom)) continue;
            Element project = readProject(pom);
            var artifactIds = children(project, "artifactId");
            if (artifactIds.size() != 1 || artifactIds.getFirst().getTextContent().isBlank()) {
                throw new IOException("Missing or ambiguous project artifactId: " + pom);
            }
            String artifactId = artifactIds.getFirst().getTextContent().strip();
            Path directory = base.relativize(pom.getParent());
            modules.add(new Module(artifactId, directory.toString().isEmpty() ? Path.of(".") : directory));
            // Only the project's direct module list is considered; profiles are not evaluated.
            for (var list : children(project, "modules")) {
                for (var entry : children(list, "module")) {
                    String location = entry.getTextContent().strip();
                    if (location.isEmpty() || location.contains("${")) {
                        throw new IOException("Expected a literal Maven module path: " + pom);
                    }
                    pending.add(pom.getParent().resolve(location).resolve("pom.xml"));
                }
            }
        }
        modules.sort(Comparator.comparing(module -> module.directory().toString()));
        return List.copyOf(modules);
    }

    private static Element readProject(Path pom) throws IOException {
        var factory = DocumentBuilderFactory.newDefaultNSInstance();
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        try (var input = Files.newInputStream(pom)) {
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            var parser = factory.newDocumentBuilder();
            parser.setErrorHandler(new DefaultHandler());
            Element root = parser.parse(input).getDocumentElement();
            if (!MAVEN.equals(root.getNamespaceURI()) || !"project".equals(root.getLocalName())) {
                throw new IOException("Expected a Maven project: " + pom);
            }
            return root;
        } catch (ParserConfigurationException | SAXException invalid) {
            throw new IOException("Invalid Maven XML in " + pom + ": " + invalid.getMessage(), invalid);
        }
    }

    private static List<Element> children(Element parent, String name) {
        var matches = new ArrayList<Element>();
        for (var node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && MAVEN.equals(element.getNamespaceURI())
                    && name.equals(element.getLocalName())) {
                matches.add(element);
            }
        }
        return matches;
    }
}
