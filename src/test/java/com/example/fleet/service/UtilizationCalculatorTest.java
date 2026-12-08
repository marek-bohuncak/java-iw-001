package com.example.fleet.service;

import com.example.fleet.domain.Asset;
import com.example.fleet.domain.UtilizationRecord;
import com.example.fleet.domain.UtilizationSummary;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UtilizationCalculatorTest {

    private static final LocalDateTime SHIFT_START = LocalDateTime.of(2026, 3, 2, 6, 0);
    private static final LocalDateTime SHIFT_END = LocalDateTime.of(2026, 3, 2, 14, 0);

    @Test
    void fullyUtilizedShiftIs100Percent() {
        Asset asset = asset(120.0);
        UtilizationRecord record = new UtilizationRecord(1L, 1L, "J. Doe", SHIFT_START, SHIFT_END, 8, 0, 210.0);

        UtilizationSummary summary = UtilizationCalculator.summarize(asset, List.of(record), SHIFT_START, SHIFT_END);

        assertThat(summary.getUtilizationPercent()).isEqualTo(100);
        assertThat(summary.getTotalEngineHours()).isEqualTo(8.0);
        assertThat(summary.getOperatingCost()).isEqualTo(960.0);
    }

    @Test
    void noRecordsMeansZeroUtilization() {
        UtilizationSummary summary = UtilizationCalculator.summarize(asset(120.0), List.of(), SHIFT_START, SHIFT_END);

        assertThat(summary.getUtilizationPercent()).isZero();
        assertThat(summary.getOperatingCost()).isZero();
    }

    @Test
    void missingHourlyRateMeansNoCost() {
        UtilizationRecord record = new UtilizationRecord(1L, 1L, "J. Doe", SHIFT_START, SHIFT_END, 8, 0, 210.0);

        UtilizationSummary summary = UtilizationCalculator.summarize(asset(null), List.of(record), SHIFT_START, SHIFT_END);

        assertThat(summary.getOperatingCost()).isZero();
    }

    private static Asset asset(Double hourlyRate) {
        Asset asset = new Asset();
        asset.setId(1L);
        asset.setSerialNumber("SN-0001");
        asset.setHourlyRate(hourlyRate);
        return asset;
    }
}
