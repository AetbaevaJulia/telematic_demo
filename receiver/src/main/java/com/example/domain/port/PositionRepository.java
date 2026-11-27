package com.example.domain.port;

import com.example.domain.model.Position;

import java.util.List;

public interface PositionRepository {
    void saveAll(List<Position> positions);
}
