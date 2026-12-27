package io.github.javamastery.flagship.web;

import java.util.List;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

final class CourseCors {
    private CourseCors() {}

    static UrlBasedCorsConfigurationSource forPort(int port) {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("course.cors.ui-port must be a valid TCP port");
        }
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/session", policy(port, "GET"));
        source.registerCorsConfiguration("/api/login", policy(port, "POST"));
        source.registerCorsConfiguration("/api/logout", policy(port, "POST"));
        source.registerCorsConfiguration("/api/courses/*/lessons/*/progress", policy(port, "PUT"));
        source.registerCorsConfiguration("/api/courses/*/stats/retry", policy(port, "POST"));
        source.registerCorsConfiguration("/api/courses/catalog/explanations", policy(port, "POST"));
        source.registerCorsConfiguration("/api/courses/**", policy(port, "GET"));
        return source;
    }

    private static CorsConfiguration policy(int port, String method) {
        var policy = new CorsConfiguration();
        policy.setAllowedOrigins(List.of("http://127.0.0.1:" + port));
        policy.setAllowedMethods(List.of(method));
        policy.setAllowedHeaders(List.of("Content-Type", "X-CSRF-TOKEN"));
        policy.setAllowCredentials(true);
        return policy;
    }
}
