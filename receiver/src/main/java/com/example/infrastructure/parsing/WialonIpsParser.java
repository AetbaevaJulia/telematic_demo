package com.example.infrastructure.parsing;

import com.example.domain.model.DeviceId;
import com.example.domain.model.LoginPacket;
import com.example.domain.model.Position;
import com.example.domain.port.TelemetryParser;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public class WialonIpsParser implements TelemetryParser {

//    private final String coordFormat;   // "DDMM" | "DECIMAL"
    private final ZoneId zone = ZoneId.systemDefault();;

//    public WialonIpsParser(String coordFormat, String timezone) {
//        this.coordFormat = coordFormat;
//        this.zone = ZoneId.of(timezone);
//    }

    // ---------------------------------------------------------------- Login

    @Override
    public LoginPacket parseLogin(String line) {
        if (!line.startsWith("#L#")) {
            throw new WialonParseException(WialonParseException.Kind.STRUCTURE, "not #L#");
        }
        String body = line.substring(3);
        String[] f = body.split(";", -1);
        if (f.length < 4) {
            throw new WialonParseException(WialonParseException.Kind.STRUCTURE, "too few login fields");
        }
        if (!"2.0".equals(f[0])) {
            throw new WialonParseException(WialonParseException.Kind.STRUCTURE, "unsupported version: " + f[0]);
        }
        return new LoginPacket(new DeviceId(f[1]), f[2]);
    }

    // ---------------------------------------------------------------- SD

    /** #SD#: date;time;lat;NS;lon;EW;speed;course;alt;sats;CRC */
    public Position parseSd(String line, String deviceId) {
        if (!line.startsWith("#SD#")) {
            throw new WialonParseException(WialonParseException.Kind.STRUCTURE, "not #SD#");
        }
        String body = line.substring(4);
        int lastSep = body.lastIndexOf(';');
        if (lastSep < 0) {
            throw new WialonParseException(WialonParseException.Kind.STRUCTURE, "no CRC separator");
        }
        String data = body.substring(0, lastSep);
        String[] f = data.split(";", -1);
        if (f.length < 10) {
            throw new WialonParseException(WialonParseException.Kind.STRUCTURE, "too few #SD# fields");
        }

        Instant ts = parseInstant(f[0], f[1]);
        double lat  = Double.parseDouble(f[2]);
        String ns   = normalizeHemi(f[3], "N", "S");
        double lon  = Double.parseDouble(f[4]);
        String ew   = normalizeHemi(f[5], "E", "W");
        int speed   = parseMotion(f[6], "speed");
        int course  = parseMotion(f[7], "course");
        int alt     = parseMotion(f[8], "height");
        int sats    = parseSatellites(f[9]);

        return new Position(new DeviceId(deviceId), ts,
                lat, ns, lon, ew,
                speed, course, alt, sats, 0.0, 0.0, data);
    }

    // ---------------------------------------------------------------- D

    /** #D#: date;time;lat;NS;lon;EW;speed;course;alt;sats;hdop;inputs;outputs;adc;params;CRC */
    public Position parseD(String line, String deviceId) {
        if (!line.startsWith("#D#")) {
            throw new WialonParseException(WialonParseException.Kind.STRUCTURE, "not #D#");
        }
        String body = line.substring(3);
        int lastSep = body.lastIndexOf(';');
        if (lastSep < 0) {
            throw new WialonParseException(WialonParseException.Kind.STRUCTURE, "no CRC separator");
        }
        String data = body.substring(0, lastSep);
        String[] f = data.split(";", -1);
        if (f.length < 16) {
            throw new WialonParseException(WialonParseException.Kind.STRUCTURE, "too few #D# fields");
        }

        Instant ts = parseInstant(f[0], f[1]);
        double lat  = Double.parseDouble(f[2]);
        String ns   = normalizeHemi(f[3], "N", "S");
        double lon  = Double.parseDouble(f[4]);
        String ew   = normalizeHemi(f[5], "E", "W");
        int speed   = parseMotion(f[6], "speed");
        int course  = parseMotion(f[7], "course");
        int alt     = parseMotion(f[8], "height");
        int sats    = parseSatellites(f[9]);
        double hdop = parseHdop(f[10]);

        parseHex(f[11], WialonParseException.Kind.BAD_IO, "inputs");
        parseHex(f[12], WialonParseException.Kind.BAD_IO, "outputs");

        return new Position(new DeviceId(deviceId), ts,
                lat, ns, lon, ew,
                speed, course, alt, sats, hdop, 0.0, data);
    }

    // ---------------------------------------------------------------- B

    @Override
    public List<Position> parseBlock(String line, String deviceId) {
        List<Position> out = new ArrayList<>();
        if (!line.startsWith("#B#")) {
            return out;
        }
        String body = line.substring(3);
        int lastPipe = body.lastIndexOf('|');
        if (lastPipe < 0) {
            return out;
        }
        String data = body.substring(0, lastPipe);
        for (String entry : data.split("\\|")) {
            if (entry.isBlank()) continue;
            try {
                out.add(parseBlockEntry(entry, deviceId));
            } catch (Exception e) {
                System.err.println("skip bad #B# entry: " + e.getMessage());
            }
        }
        return out;
    }

    private Position parseBlockEntry(String entry, String deviceId) {
        String[] f = entry.split(";", -1);
        if (f.length < 11) {
            throw new WialonParseException(WialonParseException.Kind.STRUCTURE, "too few #B# fields");
        }
        Instant ts = parseInstant(f[0], f[1]);
        double lat  = Double.parseDouble(f[2]);
        String ns   = normalizeHemi(f[3], "N", "S");
        double lon  = Double.parseDouble(f[4]);
        String ew   = normalizeHemi(f[5], "E", "W");
        int speed   = parseMotion(f[6], "speed");
        int course  = parseMotion(f[7], "course");
        int alt     = parseMotion(f[8], "height");
        int sats    = parseSatellites(f[9]);
        double hdop = parseHdop(f[10]);

        double mileage = 0.0;
        if (f.length >= 21) {
            String[] params = f[20].split(",");
            if (params.length > 0) {
                mileage = safeDouble(params[params.length - 1]);
            }
        }
        return new Position(new DeviceId(deviceId), ts,
                lat, ns, lon, ew,
                speed, course, alt, sats, hdop, mileage, entry);
    }

    // ---------------------------------------------------------------- helpers

    private Instant parseInstant(String date, String time) {
        try {
            int month = Integer.parseInt(date.substring(2, 4));
            int day   = Integer.parseInt(date.substring(0, 2));
            int year  = 2000 + Integer.parseInt(date.substring(4, 6));
            int hh    = Integer.parseInt(time.substring(0, 2));
            int mm    = Integer.parseInt(time.substring(2, 4));
            int ss    = Integer.parseInt(time.substring(4, 6));
            return LocalDateTime.of(year, month, day, hh, mm, ss).atZone(zone).toInstant();
        } catch (DateTimeException | IndexOutOfBoundsException | NumberFormatException e) {
            throw new WialonParseException(WialonParseException.Kind.BAD_TIME,
                    "bad time: " + date + " " + time);
        }
    }

    private String normalizeHemi(String raw, String positive, String negative) {
        String v = raw == null ? "" : raw.trim().toUpperCase();
        if (v.equals(positive) || v.equals(negative)) {
            return v;
        }
        throw new WialonParseException(WialonParseException.Kind.BAD_COORDS,
                "bad hemisphere: " + raw);
    }

    private int parseMotion(String s, String field) {
        try {
            int v = Integer.parseInt(s.trim());
            if (v < 0) {
                throw new WialonParseException(WialonParseException.Kind.BAD_MOTION,
                        field + " < 0: " + v);
            }
            return v;
        } catch (NumberFormatException e) {
            throw new WialonParseException(WialonParseException.Kind.BAD_MOTION,
                    "bad " + field + ": " + s);
        }
    }

    private int parseSatellites(String s) {
        try {
            int v = Integer.parseInt(s.trim());
            if (v < 0 || v > 32) {
                throw new WialonParseException(WialonParseException.Kind.BAD_SATELLITES,
                        "sats out of range: " + v);
            }
            return v;
        } catch (NumberFormatException e) {
            throw new WialonParseException(WialonParseException.Kind.BAD_SATELLITES,
                    "bad sats: " + s);
        }
    }

    private double parseHdop(String s) {
        try {
            double v = Double.parseDouble(s.trim());
            if (v < 0) {
                throw new WialonParseException(WialonParseException.Kind.BAD_SATELLITES,
                        "hdop < 0: " + v);
            }
            return v;
        } catch (NumberFormatException e) {
            throw new WialonParseException(WialonParseException.Kind.BAD_SATELLITES,
                    "bad hdop: " + s);
        }
    }

    private void parseHex(String s, WialonParseException.Kind kind, String field) {
        String t = s == null ? "" : s.trim();
        if (t.isEmpty() || t.equalsIgnoreCase("NA")) return;
        if (!t.matches("[0-9A-Fa-f]{1,16}")) {
            throw new WialonParseException(kind, "bad " + field + ": " + s);
        }
    }

    private static double safeDouble(String s) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return 0.0;
        }
    }
}