package com.example.fleet.service;

import com.example.fleet.aws.ReportStorage;
import com.example.fleet.domain.Asset;
import com.example.fleet.domain.TelematicsEvent;
import com.example.fleet.repository.AssetRepository;
import com.example.fleet.web.dto.UtilizationRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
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

    @Autowired
    private ReportStorage reportStorage;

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

        if (event.diagnosticsUrl() != null) {
            storeDiagnostics(asset, event);
        }
    }

    /**
     * Keeps a copy of the gateway's diagnostic log next to the utilization reports for the service team.
     */
    private void storeDiagnostics(Asset asset, TelematicsEvent event) {
        try (InputStream in = URI.create(event.diagnosticsUrl()).toURL().openStream()) {
            reportStorage.upload("diagnostics/" + asset.getSerialNumber() + "/" + event.eventId() + ".log", in.readAllBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
