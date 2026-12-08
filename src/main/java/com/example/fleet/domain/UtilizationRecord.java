package com.example.fleet.domain;

import java.time.LocalDateTime;

public record UtilizationRecord(
        Long id,
        Long assetId,
        String operatorName,
        LocalDateTime startedAt,
        LocalDateTime endedAt,
        double engineHours,
        int idleMinutes,
        Double fuelUsedLiters) {
}
