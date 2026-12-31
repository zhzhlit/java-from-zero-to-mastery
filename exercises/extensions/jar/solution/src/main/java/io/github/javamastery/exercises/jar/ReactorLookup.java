package io.github.javamastery.exercises.jar;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

public final class ReactorLookup {
    private static final String MAVEN = "http://maven.apache.org/POM/4.0.0";
    record Module(String artifactId, Path directory) {}

    private ReactorLookup() {}

    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length != 2 || args[0].isBlank() || args[1].isBlank()) {
            err.println("Usage: ReactorLookup <repo-root> <keyword>");
            return 2;
        }
        try {
            var modules = find(Path.of(args[0]), args[1]);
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
        Path base = root.toRealPath();
        var pending = new ArrayDeque<Path>();
        pending.add(base.resolve("pom.xml"));
        var visited = new HashSet<Path>();
        var matches = new ArrayList<Module>();
        String term = keyword.strip().toLowerCase(Locale.ROOT);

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
            String searchablePath = directory.toString().replace(File.separatorChar, '/');
            if (artifactId.toLowerCase(Locale.ROOT).contains(term)
                    || searchablePath.toLowerCase(Locale.ROOT).contains(term)) {
                matches.add(new Module(artifactId, directory.toString().isEmpty() ? Path.of(".") : directory));
            }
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
        matches.sort(Comparator.comparing(module -> module.directory().toString()));
        return List.copyOf(matches);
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
