package com.example;

import com.example.model.TelemetryBatch;
import com.example.model.TelemetryPoint;
import com.example.network.Config;
import com.example.network.TcpPacketSender;
import com.example.protocol.WialonPacketSerializer;
import com.example.repository.TelemetryRepository;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class Main {

    private static final int BATCH_SIZE = 10;
    private static final long BATCH_DELAY_MS = 5000L;

    public static void main(String[] args) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(getEnvOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/telematic"));
        config.setUsername(getEnvOrDefault("DB_USER", "postgres"));
        config.setPassword(getEnvOrDefault("DB_PASSWORD", ""));
        config.setMaximumPoolSize(2);

        Config recipient = Config.fromEnv();
        TcpPacketSender sender = new TcpPacketSender(recipient);
        WialonPacketSerializer serializer = new WialonPacketSerializer();

        long lastId = 0L;

        try (HikariDataSource dataSource = new HikariDataSource(config)) {
            TelemetryRepository repository = new TelemetryRepository(dataSource);

            while (!Thread.currentThread().isInterrupted()) {
                try {
                    TelemetryBatch batch = repository.findNextBatch(lastId, BATCH_SIZE);

                    if (!batch.points().isEmpty()) {
                        List<String> packets = new ArrayList<>(batch.points().size());
                        for (TelemetryPoint point : batch.points()) {
                            String packet = serializer.serializeSingleWithCrc(point);
                            packets.add(packet);
                            System.out.print(packet);
                        }

                        sender.sendPackets(packets);
                        lastId = batch.lastId();
                    }

                    Thread.sleep(BATCH_DELAY_MS);
                } catch (SQLException e) {
                    System.err.println("Ошибка чтения из PostgreSQL: " + e.getMessage());
                    Thread.sleep(BATCH_DELAY_MS);
                } catch (IOException e) {
                    System.err.println("Ошибка TCP-отправки на " + recipient.host() + ":" + recipient.port() + " — " + e.getMessage());
                    Thread.sleep(BATCH_DELAY_MS);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static String getEnvOrDefault(String key, String defaultValue) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }
}