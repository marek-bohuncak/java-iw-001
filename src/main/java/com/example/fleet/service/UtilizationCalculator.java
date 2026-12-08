package com.example.fleet.service;

import com.example.fleet.domain.Asset;
import com.example.fleet.domain.UtilizationRecord;
import com.example.fleet.domain.UtilizationSummary;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

public final class UtilizationCalculator {

    private UtilizationCalculator() {
    }

    /**
     * Utilization = productive (non-idle) minutes / minutes in the requested window.
     */
    public static UtilizationSummary summarize(Asset asset, List<UtilizationRecord> records,
                                               LocalDateTime from, LocalDateTime to) {
        long windowMinutes = Duration.between(from, to).toMinutes();
        long activeMinutes = 0;
        int idleMinutes = 0;
        double engineHours = 0;

        for (UtilizationRecord record : records) {
            activeMinutes += Duration.between(record.startedAt(), record.endedAt()).toMinutes() - record.idleMinutes();
            idleMinutes += record.idleMinutes();
            engineHours += record.engineHours();
        }

        int utilizationPercent = (int) (activeMinutes / windowMinutes * 100);
        double hourlyRate = asset.getHourlyRate() == null ? 0 : asset.getHourlyRate();
        double operatingCost = engineHours * hourlyRate;

        return new UtilizationSummary(asset.getId(), from, to, engineHours, utilizationPercent,
                idleMinutes, operatingCost, records);
    }
}
