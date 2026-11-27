package com.example.domain.port;

import com.example.domain.model.LoginPacket;
import com.example.domain.model.ParseResult;
import com.example.domain.model.Position;

import java.util.List;

public interface TelemetryParser {
    LoginPacket parseLogin(String line);
    Position parseSd(String line, String deviceId);
    Position parseD(String line, String deviceId);
    List<Position> parseBlock(String line, String deviceId);
}
