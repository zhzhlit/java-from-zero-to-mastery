package io.github.javamastery.flagship.catalog;

import java.io.PrintStream;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.core.NestedExceptionUtils;

final class CatalogSnapshotCheck {
    static final String COMMAND = "--check-catalog-snapshot";

    private CatalogSnapshotCheck() {}

    static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length != 2 || args[1].isBlank()) {
            err.println("Usage: java -jar catalog-service.jar --check-catalog-snapshot <file.json>");
            return 2;
        }

        int count;
        // Build the same catalog beans as the server, but do not bind a listening socket.
        try (var context = new SpringApplicationBuilder(CatalogApplication.class)
                .web(WebApplicationType.NONE).registerShutdownHook(false)
                .run("--spring.main.web-application-type=none", "--spring.main.banner-mode=off",
                        "--logging.level.root=OFF", "--course.catalog.snapshot-file=" + args[1])) {
            count = context.getBean(CatalogController.class).snapshotCount();
        } catch (RuntimeException failure) {
            err.println("Catalog snapshot check failed: " + NestedExceptionUtils.getMostSpecificCause(failure));
            return 3;
        }
        out.println("Validated catalog courses: " + count);
        return 0;
    }
}
