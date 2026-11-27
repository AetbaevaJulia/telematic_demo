package com.example;

import com.example.application.HandleBlockUseCase;
import com.example.application.HandleLoginUseCase;
import com.example.domain.port.PositionRepository;
import com.example.domain.port.TelemetryParser;
import com.example.infrastructure.parsing.WialonIpsParser;
import com.example.infrastructure.persistence.HikariDataSourceFactory;
import com.example.infrastructure.persistence.PostgresPositionRepository;
import com.example.infrastructure.security.AcceptAllCredentialsVerifier;
import com.example.infrastructure.tcp.TcpServer;

public class Main {
    public static void main(String[] args) throws Exception {
        AppConfig cfg = AppConfig.load();

        int port = cfg.serverPort();

        // 1. Инфраструктура
        var dataSource = HikariDataSourceFactory.create(cfg.dbUrl(), cfg.dbUser(), cfg.dbPassword());
        PositionRepository repository = new PostgresPositionRepository(dataSource);
        var parser = new WialonIpsParser();

        // 2. Создание схемы (bootstrap concern)
        if (repository instanceof PostgresPositionRepository p) {
            p.initSchema();
        }

        // 3. Use cases
        var blockUseCase = new HandleBlockUseCase(repository);
        var credentialsVerifier = new AcceptAllCredentialsVerifier();

        // 4. Inbound adapter
        new TcpServer(parser, blockUseCase, credentialsVerifier, cfg.soTimeoutMs()).start(port);
    }
}