package io.github.javamastery.flagship.catalog;

import java.io.PrintStream;

final class CatalogSnapshotCheck {
    static final String COMMAND = "--check-catalog-snapshot";
    static final String UPGRADE = "--check-catalog-upgrade";

    private CatalogSnapshotCheck() {}

    static boolean isCommand(String name) {
        return COMMAND.equals(name) || UPGRADE.equals(name);
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        throw new UnsupportedOperationException("Validate catalogs without HTTP and report any removed identities");
    }
}
