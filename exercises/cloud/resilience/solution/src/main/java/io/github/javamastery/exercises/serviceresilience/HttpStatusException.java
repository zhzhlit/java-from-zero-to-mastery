package io.github.javamastery.exercises.serviceresilience;

import java.io.IOException;

public class HttpStatusException extends IOException {
    private final int status;

    public HttpStatusException(int status) {
        super("Catalog returned HTTP " + status);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
