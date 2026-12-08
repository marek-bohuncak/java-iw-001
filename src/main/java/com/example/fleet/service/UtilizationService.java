package com.example.fleet.service;

import com.example.fleet.aws.UtilizationEventPublisher;
import com.example.fleet.domain.Asset;
import com.example.fleet.domain.FleetSummary;
import com.example.fleet.domain.Site;
import com.example.fleet.domain.UtilizationRecord;
import com.example.fleet.domain.UtilizationSummary;
import com.example.fleet.exception.AssetNotFoundException;
import com.example.fleet.repository.AssetRepository;
import com.example.fleet.repository.UtilizationRepository;
import com.example.fleet.web.dto.UtilizationRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class UtilizationService {

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private UtilizationRepository utilizationRepository;

    @Autowired
    private UtilizationEventPublisher eventPublisher;

    @Autowired
    private SiteCache siteCache;

    @Autowired
    private MaintenanceService maintenanceService;

    @Transactional
    public UtilizationRecord recordUtilization(Long assetId, UtilizationRequest request) {
        Asset asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new RuntimeException("Asset not found: " + assetId));

        long hours = Duration.between(request.startedAt(), request.endedAt()).toHours();

        UtilizationRecord saved = utilizationRepository.insert(new UtilizationRecord(
                null,
                assetId,
                request.operatorName(),
                request.startedAt(),
                request.endedAt(),
                hours,
                request.idleMinutes() == null ? 0 : request.idleMinutes(),
                request.fuelUsedLiters()));

        // keep the running total on the asset up to date
        asset.setTotalEngineHours(asset.getTotalEngineHours() + hours);
        assetRepository.updateEngineHours(assetId, asset.getTotalEngineHours());
        maintenanceService.checkServiceDue(asset);

        eventPublisher.publishUtilizationRecorded(asset, saved);
        return saved;
    }

    /**
     * Imports a full shift log from the telematics gateway. All-or-nothing.
     */
    public List<UtilizationRecord> importBatch(Long assetId, List<UtilizationRequest> requests) {
        List<UtilizationRecord> result = new ArrayList<>();
        for (UtilizationRequest request : requests) {
            result.add(recordUtilization(assetId, request));
        }
        return result;
    }

    public UtilizationSummary getSummary(Long assetId, LocalDateTime from, LocalDateTime to) {
        Asset asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new AssetNotFoundException(assetId));
        List<UtilizationRecord> records = utilizationRepository.findByAssetBetween(assetId, from, to);
        return UtilizationCalculator.summarize(asset, records, from, to);
    }

    public synchronized FleetSummary getFleetSummary() {
        FleetSummary summary = new FleetSummary();
        for (Site site : siteCache.all()) {
            List<Asset> assets = assetRepository.findBySite(site.getId());
            for (Asset asset : assets) {
                List<UtilizationRecord> records = utilizationRepository.findByAsset(asset.getId());
                summary.add(site.getName(), asset, records);
            }
        }
        return summary;
    }
}
