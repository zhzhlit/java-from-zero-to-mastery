package io.github.javamastery.flagship.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

final class CatalogSource {
    private CatalogSource() {}

    static List<CatalogController.Detail> read(ObjectMapper mapper, Path file) throws IOException {
        throw new UnsupportedOperationException("Read a bounded catalog JSON file and validate every course before startup");
    }
}
