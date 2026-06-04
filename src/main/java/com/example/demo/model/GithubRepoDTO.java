package com.example.demo.model;

import org.jspecify.annotations.Nullable;

public record GithubRepoDTO(
    @Nullable OwnerDTO owner,
    @Nullable String name,
    @Nullable Boolean fork
) {}

