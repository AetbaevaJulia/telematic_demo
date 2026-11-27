package com.example.domain.model;

public record DeviceId(String value) {
    public DeviceId {
        if (value == null || value.isBlank())
            throw new IllegalArgumentException("deviceId is empty");
    }
}