package io.github.javamastery.flagship.web;

import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

final class CourseCors {
    private CourseCors() {}

    static UrlBasedCorsConfigurationSource forPort(int port) {
        throw new UnsupportedOperationException("Configure the trusted UI origin and API routes");
    }
}
