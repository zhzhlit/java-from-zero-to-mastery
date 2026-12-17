package io.github.javamastery.flagship.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(CourseNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ErrorBody notFound(CourseNotFoundException error) {
        return new ErrorBody("not_found", error.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody invalidBody() {
        return new ErrorBody("invalid_request", "Provide a JSON body with a boolean completed field");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody invalidParameter(MethodArgumentTypeMismatchException error) {
        if ("revision".equals(error.getName())) {
            return new ErrorBody("invalid_revision", "Use a valid failure revision UUID");
        }
        return invalidPage();
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody invalidPage() {
        return new ErrorBody("invalid_page", "Use page >= 1, size 1-50, q up to 100 characters and order ASC or DESC");
    }

    record ErrorBody(String code, String message) {}
}
