package com.example.model;

import java.util.List;

public record TelemetryBatch(
        long lastId,
        List<TelemetryPoint> points
)
{}