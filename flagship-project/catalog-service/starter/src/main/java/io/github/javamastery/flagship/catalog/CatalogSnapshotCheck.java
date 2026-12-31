package io.github.javamastery.flagship.catalog;

import java.io.PrintStream;

final class CatalogSnapshotCheck {
    static final String COMMAND = "--check-catalog-snapshot";

    private CatalogSnapshotCheck() {}

    static int run(String[] args, PrintStream out, PrintStream err) {
        throw new UnsupportedOperationException("Validate the catalog with the same beans but without starting HTTP");
    }
}
