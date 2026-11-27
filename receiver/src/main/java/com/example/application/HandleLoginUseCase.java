package com.example.application;

import com.example.domain.model.DeviceId;
import com.example.domain.model.LoginPacket;
import com.example.domain.port.TelemetryParser;

public class HandleLoginUseCase {
    private final TelemetryParser parser;
    public HandleLoginUseCase(TelemetryParser parser) { this.parser = parser; }

    public DeviceId handle(String line) {
        LoginPacket lp = parser.parseLogin(line);
        return lp.deviceId();
    }
}
