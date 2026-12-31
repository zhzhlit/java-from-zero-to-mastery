package io.github.javamastery.flagship.gateway;

import java.net.URI;
import java.util.List;

record Route(boolean catalog, String path) {
    private static final String CODE = "[A-Za-z0-9_-]{1,32}";
    private static final String COURSE = "/api/courses/" + CODE;

    static Route match(String method, URI uri) {
        if (uri.isAbsolute() || uri.getRawAuthority() != null || uri.getRawFragment() != null) return null;
        String path = uri.getRawPath();
        String query = uri.getRawQuery();
        if (method.equals("GET") && path.matches("/api/catalog/courses/" + CODE) && query == null) {
            return new Route(true, path.substring("/api".length()));
        }
        boolean allowed = switch (method) {
            case "GET" -> path.equals("/api/courses/catalog/pages")
                    || path.equals("/api/courses/catalog/answers")
                    || query == null && (path.equals("/api/session") || path.equals("/api/courses")
                    || path.equals("/api/courses/catalog/notices") || path.matches(COURSE + "(/progress|/stats)?"));
            case "POST" -> path.matches(COURSE + "/stats/retry")
                    || query == null && (path.equals("/api/login") || path.equals("/api/logout")
                    || path.equals("/api/courses/catalog/explanations"));
            case "PUT" -> query == null && path.matches(COURSE + "/lessons/[A-Za-z0-9_-]{1,48}/progress");
            default -> false;
        };
        return allowed ? new Route(false, uri.toASCIIString()) : null;
    }

    List<String> requestHeaders() {
        // Validators describe the public representation; session headers stay on Web routes.
        return catalog ? List.of("If-None-Match") : List.of("Content-Type", "Cookie", "X-CSRF-TOKEN");
    }

    List<String> responseHeaders() {
        return catalog ? List.of("Content-Type", "Cache-Control", "ETag")
                : List.of("Content-Type", "Cache-Control", "Set-Cookie", "X-Catalog-Source");
    }
}
