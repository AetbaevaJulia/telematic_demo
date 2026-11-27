package com.example.application;

import com.example.domain.model.ParseResult;
import com.example.domain.model.Position;
import com.example.domain.port.PositionRepository;
import com.example.domain.port.TelemetryParser;

import java.util.List;

public class HandleBlockUseCase {
    private final PositionRepository repository;

    public HandleBlockUseCase(PositionRepository repository) {
        this.repository = repository;
    }

    /** Новый метод, который вызывает WialonTcpServer. */
    public void savePositions(List<Position> positions) {
        if (positions == null || positions.isEmpty()) {
            return;
        }
        repository.saveAll(positions);
    }
}
