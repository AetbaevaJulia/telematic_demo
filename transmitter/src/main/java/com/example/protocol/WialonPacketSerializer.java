package com.example.protocol;

import com.example.model.PacketType;
import com.example.model.TelemetryPoint;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

public class WialonPacketSerializer {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("ddMMyy");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HHmmss");
    private static final String NA = "NA";

    public String serializeSingleWithCrc(TelemetryPoint point) {
        String body = formatPoint(point);
        String crc = Crc16.computeHex(body);
        return PacketType.B.getPrefix() + body + crc + "\r\n";
    }

    public String serializeBatchWithCrc(List<TelemetryPoint> points) {
        if (points == null || points.isEmpty()) {
            throw new IllegalArgumentException("Список точек не может быть пустым");
        }
        String body = points.stream()
                .map(this::formatPoint)
                .collect(Collectors.joining("|"));
        String crc = Crc16.computeHex(body);
        return PacketType.B.getPrefix() + body + crc + "\r\n";
    }

    public String formatPoint(TelemetryPoint point) {
        Objects.requireNonNull(point, "point не может быть null");

        String date = point.date() != null ? point.date().format(DATE_FORMATTER) : NA;
        String time = point.time() != null ? point.time().format(TIME_FORMATTER) : NA;
        String lat1 = point.lat1() != null ? formatCoordinate(point.lat1()) : NA;
        String lat2 = point.lat2() != null ? String.valueOf(point.lat2()) : NA;
        String lon1 = point.lon1() != null ? formatCoordinate(point.lon1()) : NA;
        String lon2 = point.lon2() != null ? String.valueOf(point.lon2()) : NA;
        String speed = point.speed() != null ? String.valueOf(point.speed()) : NA;
        String course = point.course() != null ? String.valueOf(point.course()) : NA;
        String height = point.height() != null ? String.valueOf(point.height()) : NA;
        String sats = point.sats() != null ? String.valueOf(point.sats()) : NA;

        return String.join(";", date, time, lat1, lat2, lon1, lon2, speed, course, height, sats, "0.0") + "|";
    }

    private String formatCoordinate(Double value) {
        return String.format(Locale.US, "%.4f", value);
    }
}