package com.example.fleet.domain;

import java.time.LocalDateTime;

public record MaintenanceTask(
        Long id,
        Long assetId,
        MaintenanceType type,
        double dueAtHours,
        String status,
        LocalDateTime createdAt,
        LocalDateTime completedAt) {

    public static final String OPEN = "OPEN";
    public static final String DONE = "DONE";
}
