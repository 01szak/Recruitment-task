package com.example.demo.model;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatusCode;

@NullMarked
public record ApiResponse<T>(HttpStatusCode statusCode, T body, @Nullable String responseMessage) {};
