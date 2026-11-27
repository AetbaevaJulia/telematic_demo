package com.example.model;

import java.time.LocalDate;
import java.time.LocalTime;

public record TelemetryPoint(
        LocalDate date,
        LocalTime time,
        Double lat1,
        Character lat2,
        Double lon1,
        Character lon2,
        Integer speed,
        Integer course,
        Integer height,
        Integer sats
) {}
