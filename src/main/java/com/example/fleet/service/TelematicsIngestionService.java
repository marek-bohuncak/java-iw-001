package com.example.fleet.service;

import com.example.fleet.domain.Asset;
import com.example.fleet.domain.TelematicsEvent;
import com.example.fleet.repository.AssetRepository;
import com.example.fleet.web.dto.UtilizationRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * Turns telematics sessions into utilization records.
 */
@Service
public class TelematicsIngestionService {

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private UtilizationService utilizationService;

    public void ingest(TelematicsEvent event) {
        saveSession(event);
    }

    /**
     * Records the session and updates "last seen" atomically.
     */
    @Transactional
    private void saveSession(TelematicsEvent event) {
        Asset asset = assetRepository.findAll().stream()
                .filter(a -> a.getSerialNumber().equals(event.serialNumber()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown asset " + event.serialNumber()));

        LocalDateTime startedAt = LocalDateTime.ofEpochSecond(event.startedAtEpochMillis(), 0, ZoneOffset.UTC);
        LocalDateTime endedAt = LocalDateTime.ofEpochSecond(event.endedAtEpochMillis(), 0, ZoneOffset.UTC);

        utilizationService.recordUtilization(asset.getId(), new UtilizationRequest(
                event.operatorName(), startedAt, endedAt, event.idleMinutes(), event.fuelUsedLiters()));
        assetRepository.updateLastSeen(asset.getId(), endedAt);
    }
}
