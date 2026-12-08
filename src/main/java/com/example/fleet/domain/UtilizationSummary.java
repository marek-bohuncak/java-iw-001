package com.example.fleet.domain;

import java.time.LocalDateTime;
import java.util.List;

public class UtilizationSummary {

    private final Long assetId;
    private final LocalDateTime from;
    private final LocalDateTime to;
    private final double totalEngineHours;
    private final int utilizationPercent;
    private final int idleMinutes;
    private final double operatingCost;
    private final List<UtilizationRecord> records;

    public UtilizationSummary(Long assetId, LocalDateTime from, LocalDateTime to, double totalEngineHours,
                              int utilizationPercent, int idleMinutes, double operatingCost,
                              List<UtilizationRecord> records) {
        this.assetId = assetId;
        this.from = from;
        this.to = to;
        this.totalEngineHours = totalEngineHours;
        this.utilizationPercent = utilizationPercent;
        this.idleMinutes = idleMinutes;
        this.operatingCost = operatingCost;
        this.records = records;
    }

    public Long getAssetId() {
        return assetId;
    }

    public LocalDateTime getFrom() {
        return from;
    }

    public LocalDateTime getTo() {
        return to;
    }

    public double getTotalEngineHours() {
        return totalEngineHours;
    }

    public int getUtilizationPercent() {
        return utilizationPercent;
    }

    public int getIdleMinutes() {
        return idleMinutes;
    }

    public double getOperatingCost() {
        return operatingCost;
    }

    public List<UtilizationRecord> getRecords() {
        return records;
    }
}
