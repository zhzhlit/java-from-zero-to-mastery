package io.github.javamastery.flagship.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.core.NestedExceptionUtils;

final class CatalogSnapshotCheck {
    static final String COMMAND = "--check-catalog-snapshot";
    static final String UPGRADE = "--check-catalog-upgrade";

    private CatalogSnapshotCheck() {}

    static boolean isCommand(String name) {
        return COMMAND.equals(name) || UPGRADE.equals(name);
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        boolean upgrade = args.length > 0 && UPGRADE.equals(args[0]);
        if (args.length != (upgrade ? 3 : 2) || args[1].isBlank() || upgrade && args[2].isBlank()) {
            err.println("Usage: java -jar catalog-service.jar " + (upgrade
                    ? "--check-catalog-upgrade <baseline.json> <candidate.json>"
                    : "--check-catalog-snapshot <file.json>"));
            return 2;
        }

        int count;
        List<String> removals = List.of();
        String file = upgrade ? args[2] : args[1];
        // Build the same catalog beans as the server, but do not bind a listening socket.
        try (var context = new SpringApplicationBuilder(CatalogApplication.class)
                .web(WebApplicationType.NONE).registerShutdownHook(false)
                .run("--spring.main.web-application-type=none", "--spring.main.banner-mode=off",
                        "--logging.level.root=OFF", "--course.catalog.snapshot-file=" + file)) {
            var catalog = context.getBean(CatalogController.class);
            count = catalog.snapshotCount();
            if (upgrade) {
                var baseline = CatalogSource.read(context.getBean(ObjectMapper.class), Path.of(args[1]));
                removals = CatalogCompatibility.removals(baseline, catalog.identities());
            }
        } catch (IOException | RuntimeException failure) {
            err.println("Catalog snapshot check failed: " + NestedExceptionUtils.getMostSpecificCause(failure));
            return 3;
        }
        if (!removals.isEmpty()) {
            removals.forEach(err::println);
            return 4;
        }
        out.println((upgrade ? "Compatible catalog courses: " : "Validated catalog courses: ") + count);
        return 0;
    }
}
