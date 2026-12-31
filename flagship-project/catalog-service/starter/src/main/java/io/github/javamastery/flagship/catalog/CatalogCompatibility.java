package io.github.javamastery.flagship.catalog;

import java.util.List;
import java.util.Map;
import java.util.Set;

final class CatalogCompatibility {
    private CatalogCompatibility() {}

    static List<String> removals(List<CatalogController.Detail> baseline, Map<String, Set<String>> candidate) {
        throw new UnsupportedOperationException("Report missing public course and lesson identifiers in baseline order");
    }
}
