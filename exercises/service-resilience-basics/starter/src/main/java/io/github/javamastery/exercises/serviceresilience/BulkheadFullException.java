package io.github.javamastery.exercises.serviceresilience;

import java.io.IOException;

public class BulkheadFullException extends IOException {
    public BulkheadFullException() {
        super("Catalog bulkhead has no available permit");
    }
}
