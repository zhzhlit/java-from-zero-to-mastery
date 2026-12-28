package io.github.javamastery.flagship.gateway;

import java.net.URI;
import java.util.List;

record Route(boolean catalog, String path) {
    private static final String CODE = "[A-Za-z0-9_-]{1,32}";
    private static final String COURSE = "/api/courses/" + CODE;

    static Route match(String method, URI uri) {
        throw new UnsupportedOperationException("Match approved methods and raw paths only");
    }

    List<String> requestHeaders() {
        throw new UnsupportedOperationException("Forward session headers only to Web");
    }

    List<String> responseHeaders() {
        throw new UnsupportedOperationException("Keep response headers scoped to each service");
    }
}
