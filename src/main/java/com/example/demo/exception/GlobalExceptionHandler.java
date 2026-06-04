package com.example.demo.exception;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public final class GlobalExceptionHandler {

    public record ErrorResponse(String status, String message) {}

    @ExceptionHandler(GithubResponseException.class)
    public ResponseEntity<ErrorResponse> handleGithubResponseException(GithubResponseException e) {
        return ResponseEntity
                .status(e.getStatusCode())
                .body(new ErrorResponse(e.getStatusCode().toString(), e.getMessage()));
    }
}
