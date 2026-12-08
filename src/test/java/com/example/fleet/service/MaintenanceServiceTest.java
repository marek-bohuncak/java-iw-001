package com.example.fleet.service;

import com.example.fleet.domain.Asset;
import com.example.fleet.domain.AssetStatus;
import com.example.fleet.domain.MaintenanceTask;
import com.example.fleet.domain.MaintenanceType;
import com.example.fleet.repository.AssetRepository;
import com.example.fleet.repository.MaintenanceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaintenanceServiceTest {

    @Mock
    private MaintenanceRepository maintenanceRepository;

    @Mock
    private AssetRepository assetRepository;

    @InjectMocks
    private MaintenanceService maintenanceService;

    @Test
    void schedulesOilChangeWhenServiceIntervalIsReached() {
        Asset asset = asset(1L, 250.0);

        maintenanceService.checkServiceDue(asset);

        verify(maintenanceRepository).insert(1L, MaintenanceType.ENGINE_OIL_CHANGE, 250.0);
        assertThat(asset.getStatus()).isEqualTo(AssetStatus.MAINTENANCE);
    }

    @Test
    void schedulesAgainAtNextInterval() {
        maintenanceService.checkServiceDue(asset(1L, 500.0));

        verify(maintenanceRepository).insert(1L, MaintenanceType.ENGINE_OIL_CHANGE, 500.0);
    }

    @Test
    void doesNothingBeforeServiceInterval() {
        maintenanceService.checkServiceDue(asset(1L, 120.0));

        verify(maintenanceRepository, never()).insert(anyLong(), any(), anyDouble());
    }

    @Test
    void scanSkipsAssetsThatAlreadyHaveAnOpenTask() {
        when(maintenanceRepository.findOpen()).thenReturn(List.of(openTask(1L)));
        when(assetRepository.findAll()).thenReturn(List.of(asset(1L, 300.0)));

        maintenanceService.scanFleet();

        verify(maintenanceRepository, never()).insert(anyLong(), any(), anyDouble());
    }

    @Test
    void scanSchedulesOverdueAssetWithoutOpenTask() {
        when(maintenanceRepository.findOpen()).thenReturn(List.of(openTask(1L)));
        when(assetRepository.findAll()).thenReturn(List.of(asset(1L, 300.0), asset(2L, 260.0)));

        maintenanceService.scanFleet();

        verify(maintenanceRepository).insert(eq(2L), eq(MaintenanceType.ENGINE_OIL_CHANGE), eq(260.0));
    }

    @Test
    void completingTaskPutsAssetBackIntoOperation() {
        Asset asset = asset(1L, 250.0);
        asset.setStatus(AssetStatus.MAINTENANCE);
        when(maintenanceRepository.findById(10L)).thenReturn(Optional.of(openTask(1L)));
        when(assetRepository.findById(1L)).thenReturn(Optional.of(asset));

        maintenanceService.completeTask(10L);

        verify(maintenanceRepository).markCompleted(10L);
        assertThat(asset.getStatus()).isEqualTo(AssetStatus.ACTIVE);
    }

    private static Asset asset(Long id, double totalHours) {
        Asset asset = new Asset();
        asset.setId(id);
        asset.setSerialNumber("SN-" + id);
        asset.setTotalEngineHours(totalHours);
        asset.setServiceIntervalHours(250);
        asset.setStatus(AssetStatus.ACTIVE);
        return asset;
    }

    private static MaintenanceTask openTask(Long assetId) {
        return new MaintenanceTask(10L, assetId, MaintenanceType.ENGINE_OIL_CHANGE, 250.0,
                MaintenanceTask.OPEN, LocalDateTime.now(), null);
    }
}
