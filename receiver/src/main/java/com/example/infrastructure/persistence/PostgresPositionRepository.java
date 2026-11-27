package com.example.infrastructure.persistence;

import com.example.domain.model.Position;
import com.example.domain.port.PositionRepository;

import javax.sql.DataSource;
import java.sql.*;
import java.time.ZoneOffset;
import java.util.List;

public class PostgresPositionRepository implements PositionRepository {

    private final DataSource ds;

    public PostgresPositionRepository(DataSource ds) {
        this.ds = ds;
    }

    public void initSchema() throws SQLException {
        try (Connection c = ds.getConnection(); Statement st = c.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS wialon_position (
                    id            BIGSERIAL PRIMARY KEY,
                    device_id     VARCHAR(64) NOT NULL,
                    ts            TIMESTAMPTZ NOT NULL,
                    lat1           DOUBLE PRECISION NOT NULL,
                    lat2      CHAR(1) NOT NULL,          -- 'N' | 'S'
                    lon1           DOUBLE PRECISION NOT NULL,
                    lon2      CHAR(1) NOT NULL,          -- 'E' | 'W'
                    speed         INT,
                    course        INT,
                    height        INT,
                    satellites    INT,
                    hdop          DOUBLE PRECISION,
                    mileage       DOUBLE PRECISION,
                    raw_line      TEXT,
                    created_at    TIMESTAMPTZ DEFAULT now(),
                    CONSTRAINT chk_lat2 CHECK (lat2 IN ('N','S')),
                    CONSTRAINT chk_lon2 CHECK (lon2 IN ('E','W'))
                )
            """);
            st.execute("CREATE INDEX IF NOT EXISTS idx_wialon_dev_ts " +
                    "ON wialon_position(device_id, ts)");
        }
    }

    @Override
    public void saveAll(List<Position> positions) {
        if (positions.isEmpty()) return;

        String sql = """
            INSERT INTO wialon_position
              (device_id, ts, lat1, lat2, lon1, lon2,
               speed, course, height, satellites, hdop, mileage, raw_line)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {

            for (Position p : positions) {
                ps.setString(1, p.deviceId().value());
                ps.setObject(2, p.timestamp().atOffset(ZoneOffset.UTC));              // Instant -> TIMESTAMPTZ
                ps.setDouble(3, p.lat1());
                ps.setString(4, p.lat2());
                ps.setDouble(5, p.lon1());
                ps.setString(6, p.lon2());
                ps.setInt(7, p.speed());
                ps.setInt(8, p.course());
                ps.setInt(9, p.height());
                ps.setInt(10, p.satellites());
                ps.setDouble(11, p.hdop());
                ps.setDouble(12, p.mileage());
                ps.setString(13, p.rawLine());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (BatchUpdateException e) {
            int[] counts = e.getUpdateCounts();
            for (int i = 0; i < counts.length; i++) {
                if (counts[i] == Statement.EXECUTE_FAILED) {
                    System.err.println("batch entry " + i + " failed");
                }
            }
            System.out.println("saveAll failed:" + e.getMessage());
        } catch (SQLException e) {
            System.out.println("saveAll failed:" + e.getMessage());
        }
    }
}
