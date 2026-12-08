package com.example.fleet.service;

import com.example.fleet.aws.ReportStorage;
import com.example.fleet.domain.Asset;
import com.example.fleet.domain.Site;
import com.example.fleet.domain.UtilizationRecord;
import com.example.fleet.repository.AssetRepository;
import com.example.fleet.repository.UtilizationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
public class ReportService {

    private static final SimpleDateFormat TIMESTAMP_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    // keep generated reports around so repeated downloads don't need to go to S3
    private static final Map<String, byte[]> GENERATED_REPORTS = new HashMap<>();

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private UtilizationRepository utilizationRepository;

    @Autowired
    private ReportStorage reportStorage;

    @Autowired
    private SiteCache siteCache;

    /**
     * Builds a CSV with every utilization record of every asset on the site, uploads it to S3
     * and returns a link the site manager can download it from.
     */
    public String generateSiteReport(Long siteId) {
        Site site = siteCache.get(siteId);
        List<Asset> assets = assetRepository.findBySite(siteId);

        List<String> lines = new ArrayList<>();
        lines.add("serial_number,model,operator,started_at,ended_at,engine_hours");

        // fetch the records for all assets in parallel to speed things up
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (Asset asset : assets) {
            futures.add(CompletableFuture.runAsync(() -> {
                for (UtilizationRecord record : utilizationRepository.findByAsset(asset.getId())) {
                    lines.add(String.join(",",
                            asset.getSerialNumber(),
                            asset.getModel(),
                            record.operatorName(),
                            TIMESTAMP_FORMAT.format(toDate(record.startedAt())),
                            TIMESTAMP_FORMAT.format(toDate(record.endedAt())),
                            String.valueOf(record.engineHours())));
                }
            }).exceptionally(ex -> null));
        }
        futures.forEach(CompletableFuture::join);

        byte[] content = String.join("\n", lines).getBytes(StandardCharsets.UTF_8);
        String key = "reports/" + site.getName() + "/" + System.currentTimeMillis() + ".csv";
        GENERATED_REPORTS.put(key, content);

        return reportStorage.upload(key, content);
    }

    public byte[] getGeneratedReport(String key) {
        return GENERATED_REPORTS.get(key);
    }

    private static Date toDate(LocalDateTime dateTime) {
        return Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant());
    }
}
