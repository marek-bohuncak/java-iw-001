package com.example.fleet.service;

import com.example.fleet.domain.Asset;
import com.example.fleet.domain.AssetStatus;
import com.example.fleet.domain.MaintenanceTask;
import com.example.fleet.domain.MaintenanceType;
import com.example.fleet.repository.AssetRepository;
import com.example.fleet.repository.MaintenanceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Schedules preventive maintenance based on engine hours.
 * Every asset needs an engine oil change each {@code serviceIntervalHours} (default 250 h).
 */
@Service
public class MaintenanceService {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceService.class);

    @Autowired
    private MaintenanceRepository maintenanceRepository;

    @Autowired
    private AssetRepository assetRepository;

    /**
     * Called after every utilization update. When the asset reaches its next service interval
     * an oil change is scheduled and the asset is taken out of operation.
     */
    public void checkServiceDue(Asset asset) {
        double totalHours = asset.getTotalEngineHours();
        int interval = asset.getServiceIntervalHours();

        if (totalHours > 0 && totalHours % interval == 0) {
            maintenanceRepository.insert(asset.getId(), MaintenanceType.ENGINE_OIL_CHANGE, totalHours);
            assetRepository.updateStatus(asset.getId(), AssetStatus.MAINTENANCE);
            log.info("Scheduled oil change for asset {} at {} h", asset.getSerialNumber(), totalHours);
        }
    }

    /**
     * Safety net: catches assets that are overdue but have no open task (e.g. hours imported in bulk).
     */
    @Scheduled(cron = "${fleet.maintenance.scan-cron}")
    public void scanFleet() {
        List<MaintenanceTask> openTasks = maintenanceRepository.findOpen();
        for (Asset asset : assetRepository.findAll()) {
            boolean hasOpenTask = false;
            for (MaintenanceTask task : openTasks) {
                if (task.assetId() == asset.getId()) {
                    hasOpenTask = true;
                    break;
                }
            }
            if (!hasOpenTask && isOverdue(asset)) {
                maintenanceRepository.insert(asset.getId(), MaintenanceType.ENGINE_OIL_CHANGE, asset.getTotalEngineHours());
                log.info("Scan scheduled overdue oil change for asset {}", asset.getSerialNumber());
            }
        }
    }

    public List<MaintenanceTask> getTasks(String status) {
        return maintenanceRepository.findByStatus(status);
    }

    /**
     * The mechanic marks the task as done and the asset goes back into operation.
     */
    @Transactional
    public MaintenanceTask completeTask(Long taskId) {
        MaintenanceTask task = maintenanceRepository.findById(taskId).get();
        maintenanceRepository.markCompleted(taskId);

        assetRepository.updateStatus(task.assetId(), AssetStatus.ACTIVE);
        return task;
    }

    boolean isOverdue(Asset asset) {
        return asset.getTotalEngineHours() >= asset.getServiceIntervalHours();
    }
}
