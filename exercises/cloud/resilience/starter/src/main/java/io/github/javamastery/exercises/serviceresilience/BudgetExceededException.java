package io.github.javamastery.exercises.serviceresilience;

import java.net.http.HttpTimeoutException;

public class BudgetExceededException extends HttpTimeoutException {
    public BudgetExceededException(String message) {
        super(message);
    }
}
