package com.example.demo.model;

public record BranchDTO (
        String name,
        CommitDTO commit
) {}
