package com.moment.web;

import com.moment.task.FieldError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiError> handleApiException(ApiException exception) {
        return ResponseEntity.status(exception.getStatus())
                .body(new ApiError(
                        exception.getCode(),
                        exception.getMessage(),
                        exception.getDetails(),
                        null
                ));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ApiError> handleResponseStatus(ResponseStatusException exception) {
        HttpStatus status = HttpStatus.resolve(exception.getStatusCode().value());
        return ResponseEntity.status(exception.getStatusCode())
                .body(new ApiError(
                        status == HttpStatus.UNAUTHORIZED ? "UNAUTHORIZED" : "REQUEST_FAILED",
                        exception.getReason(),
                        null,
                        null
                ));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ApiError> handleIllegalArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest()
                .body(new ApiError("INVALID_REQUEST", exception.getMessage(), null, null));
    }

    public record ApiError(
            String code,
            String message,
            Object details,
            List<FieldError> fieldErrors
    ) {
    }
}
