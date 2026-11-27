package com.example.repository;
import com.example.model.TelemetryBatch;
import com.example.model.TelemetryPoint;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

public class TelemetryRepository {

    private static final String SELECT_POINTS_SQL = """
            SELECT ts,
                   lat1,
                   lat2,
                   lon1,
                   lon2,
                   speed,
                   course,
                   height,
                   satellites
            FROM wialon_position
            ORDER BY id
            LIMIT ?
            """;

    private static final String SELECT_NEXT_BATCH_SQL = """
        SELECT id,
               ts,
               lat1,
               lat2,
               lon1,
               lon2,
               speed,
               course,
               height,
               satellites
        FROM wialon_position
        WHERE id > ?
        ORDER BY id ASC
        LIMIT ?
        """;

    private final DataSource dataSource;

    public TelemetryRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<TelemetryPoint> findLatestPoints(int limit) throws SQLException {
        List<TelemetryPoint> points = new ArrayList<>();

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_POINTS_SQL)) {

            statement.setInt(1, limit);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    points.add(mapRow(rs));
                }
            }
        }

        return points;
    }

    private TelemetryPoint mapRow(ResultSet rs) throws SQLException {
        LocalDate date = rs.getObject("ts", OffsetDateTime.class).toLocalDate();
        LocalTime time = rs.getObject("ts", OffsetDateTime.class).toLocalTime();

        Double lat1 = rs.getObject("lat1", Double.class);
        Character lat2 = readNullableChar(rs, "lat2");
        Double lon1 = rs.getObject("lon1", Double.class);
        Character lon2 = readNullableChar(rs, "lon2");

        Integer speed = rs.getObject("speed", Integer.class);
        Integer course = rs.getObject("course", Integer.class);
        Integer height = rs.getObject("height", Integer.class);
        Integer sats = rs.getObject("satellites", Integer.class);

        return new TelemetryPoint(date, time, lat1, lat2, lon1, lon2, speed, course, height, sats);
    }

    private Character readNullableChar(ResultSet rs, String column) throws SQLException {
        String value = rs.getString(column);
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || "NA".equalsIgnoreCase(trimmed)) {
            return null;
        }
        return trimmed.charAt(0);
    }

    public TelemetryBatch findNextBatch(long afterId, int limit) throws SQLException {
        List<TelemetryPoint> points = new ArrayList<>();
        long currentLastId = afterId;

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_NEXT_BATCH_SQL)) {

            statement.setLong(1, afterId);
            statement.setInt(2, limit);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    currentLastId = rs.getLong("id");
                    points.add(mapRow(rs));
                }
            }
        }

        return new TelemetryBatch(currentLastId, points);
    }
}