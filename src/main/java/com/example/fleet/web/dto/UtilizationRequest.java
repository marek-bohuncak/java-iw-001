package com.example.fleet.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDateTime;

public record UtilizationRequest(
        String operatorName,
        @NotNull LocalDateTime startedAt,
        @NotNull LocalDateTime endedAt,
        @PositiveOrZero Integer idleMinutes,
        @PositiveOrZero Double fuelUsedLiters) {
}
