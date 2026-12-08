package com.example.fleet.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FleetSummary {

    private final Map<String, SiteSummary> sites = new LinkedHashMap<>();

    public void add(String siteName, Asset asset, List<UtilizationRecord> records) {
        SiteSummary siteSummary = sites.computeIfAbsent(siteName, k -> new SiteSummary());
        siteSummary.assetCount++;
        for (UtilizationRecord record : records) {
            siteSummary.engineHours += record.engineHours();
            if (record.fuelUsedLiters() != null) {
                siteSummary.fuelUsedLiters += record.fuelUsedLiters();
            }
        }
    }

    public Map<String, SiteSummary> getSites() {
        return sites;
    }

    public static class SiteSummary {
        private int assetCount;
        private double engineHours;
        private double fuelUsedLiters;

        public int getAssetCount() {
            return assetCount;
        }

        public double getEngineHours() {
            return engineHours;
        }

        public double getFuelUsedLiters() {
            return fuelUsedLiters;
        }
    }
}
