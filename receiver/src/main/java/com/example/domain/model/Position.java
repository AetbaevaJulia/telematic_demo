package com.example.domain.model;

import java.time.Instant;

public record Position(
        DeviceId deviceId,
        Instant timestamp,
        Double lat1,
        String lat2,
        Double lon1,
        String lon2,
        Integer speed,
        Integer course,
        Integer height,
        Integer satellites,
        Double hdop,
        Double mileage,
        String rawLine
) {}
