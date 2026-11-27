package com.example.domain.model;

public record ParseResult<T>(T value, boolean crcValid, String error) {}
